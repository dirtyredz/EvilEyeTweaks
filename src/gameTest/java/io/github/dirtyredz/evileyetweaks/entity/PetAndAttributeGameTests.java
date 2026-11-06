package io.github.dirtyredz.evileyetweaks.entity;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.pets.InjuredPets;
import io.github.dirtyredz.evileyetweaks.entity.pets.ShoulderPets;
import io.github.dirtyredz.evileyetweaks.entity.pets.TamablePet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.plotFloor;

/** Pet rules with a real in-level player and real wolves and parrots; attribute limits on real mobs. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PetAndAttributeGameTests {
    private static final String BATCH = "evileye_tweaks_pets";

    private PetAndAttributeGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void defaults(ServerLevel level) {
        TweaksConfig.applyPet(PetSettings.DEFAULT);
    }

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        TweaksConfig.reload();
    }

    private static Wolf wolf(GameTestHelper helper, ServerPlayer owner, BlockPos at) {
        Wolf wolf = helper.spawn(EntityType.WOLF, at);
        wolf.tame(owner);
        return wolf;
    }

    private static ServerPlayer owner(GameTestHelper helper, BlockPos at, float yaw) {
        ServerPlayer player = io.github.dirtyredz.evileyetweaks.GameTestFixtures.mockPlayer(helper);
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        player.yBodyRot = yaw;
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    /** Mock players join the real player list; take them out again. */
    private static void release(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void injuredPetsStopFightingMonsters(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, new BlockPos(0, 1, 0), 0);
        Wolf wolf = wolf(helper, owner, new BlockPos(2, 1, 2));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        check(InjuredPets.wantsToAttack(wolf, zombie), "a healthy pet fights");
        wolf.setHealth(wolf.getMaxHealth() * 0.2f);
        check(!InjuredPets.wantsToAttack(wolf, zombie), "an injured pet drops a monster");
        check(!InjuredPets.wantsToAttack(wolf, null), "and starts no new fight");
        release(helper, owner);
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void injuredPetRetreatsBehindItsOwner(GameTestHelper helper) {
        plotFloor(helper);
        // Owner at the north edge facing north (yaw 180): "behind" is the plot centre.
        ServerPlayer owner = owner(helper, new BlockPos(4, 1, 1), 180);
        Wolf wolf = wolf(helper, owner, new BlockPos(1, 1, 7));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(7, 1, 7));
        zombie.setNoAi(true);
        wolf.setTarget(zombie);
        wolf.setHealth(4);
        wolf.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1);
        check(wolf.getTarget() == null, "the injured pet breaks off the fight");
        check(((TamablePet) wolf).evileye_tweaks$lastInjuredTeleport() != Long.MIN_VALUE, "the retreat is on cooldown");
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
        check(wolf.position().distanceTo(centre) <= 4.5, "the pet lands behind its owner, at " + wolf.position());
        release(helper, owner);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void sweepsSpareOnlyYourOwnPets(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, new BlockPos(0, 1, 0), 0);
        ServerPlayer stranger = owner(helper, new BlockPos(3, 1, 0), 0);
        Wolf mine = wolf(helper, owner, new BlockPos(1, 1, 2));
        Wolf theirs = wolf(helper, stranger, new BlockPos(2, 1, 2));
        check(owner.isAlliedTo(mine), "your own pet is an ally");
        check(!owner.isAlliedTo(theirs), "someone else's pet is not");
        release(helper, owner);
        release(helper, stranger);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void petsOnlyUsePortalsWithTheirOwnerClose(GameTestHelper helper) {
        ServerPlayer owner = owner(helper, new BlockPos(0, 1, 0), 0);
        Wolf near = wolf(helper, owner, new BlockPos(1, 1, 1));
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        check(near.canChangeDimensions(helper.getLevel(), nether), "the owner is within 3 blocks");
        owner.moveTo(owner.getX() + 20, owner.getY(), owner.getZ());
        check(!near.canChangeDimensions(helper.getLevel(), nether), "a pet does not wander through a portal alone");
        Wolf wild = helper.spawn(EntityType.WOLF, new BlockPos(2, 1, 2));
        check(wild.canChangeDimensions(helper.getLevel(), nether), "wild animals are unaffected");
        release(helper, owner);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void shoulderPetsIgnoreScratchesButNotRealHits(GameTestHelper helper) {
        ServerPlayer player = owner(helper, new BlockPos(1, 1, 1), 0);
        player.setOnGround(true);
        Parrot parrot = helper.spawn(EntityType.PARROT, new BlockPos(2, 1, 2));
        parrot.tame(player);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PARROT).toString());
        parrot.saveWithoutId(tag);
        check(player.setEntityOnShoulder(tag), "the parrot should sit on the shoulder");
        parrot.discard();
        // Vanilla only lets shoulder pets off 20 ticks after they sat down; wait past that so a drop is possible.
        helper.runAfterDelay(25, () -> {
            // generic_kill bypasses the fresh player's spawn protection; the amount is what counts.
            player.hurt(helper.getLevel().damageSources().genericKill(), 0.4f);
            check(ShoulderPets.carries(player), "a 0.4 hit no longer drops the parrot (vanilla drops on any hit)");
            player.invulnerableTime = 0;
            player.hurt(helper.getLevel().damageSources().genericKill(), 2f);
            check(!ShoulderPets.carries(player), "a real hit does");
            release(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void attributeMaximaAreRaisedWithoutClampingSavedValues(GameTestHelper helper) {
        RangedAttribute health = (RangedAttribute) BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace("generic.max_health"));
        check(health.getMaxValue() == 1_000_000, "max health limit should be one million, is " + health.getMaxValue());
        check(health.getMinValue() == 1, "the minimum stays vanilla");
        for (String id : new String[]{"generic.armor", "generic.armor_toughness", "generic.attack_damage", "generic.attack_knockback"}) {
            RangedAttribute attribute = (RangedAttribute) BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace(id));
            check(attribute.getMaxValue() == 1_000_000, id + " limit should be one million, is " + attribute.getMaxValue());
        }
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000);
        CompoundTag saved = new CompoundTag();
        zombie.saveWithoutId(saved);
        Zombie copy = EntityType.ZOMBIE.create(helper.getLevel());
        copy.load(saved);
        check(copy.getAttributeValue(Attributes.MAX_HEALTH) == 5000, "5000 max health survives a save, got "
                + copy.getAttributeValue(Attributes.MAX_HEALTH));
        zombie.discard();
        helper.succeed();
    }
}
