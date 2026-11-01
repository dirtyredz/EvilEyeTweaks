package io.github.dirtyredz.evileyetweaks.entity;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.DespawnSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.despawn.DespawnRecord;
import io.github.dirtyredz.evileyetweaks.entity.despawn.DespawnState;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import io.github.dirtyredz.evileyetweaks.entity.despawn.mixin.TrialSpawnerDataAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/** Real mobs: pick-up persistence, despawn drops, spawner and trial-spawner rules, endermen, old saves. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DespawnRuleGameTests {
    private static final String BATCH = "evileye_tweaks_despawn";

    private DespawnRuleGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void defaults(ServerLevel level) {
        TweaksConfig.applyDespawn(DespawnSettings.DEFAULT);
    }

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        TweaksConfig.reload();
    }

    private static Zombie zombie(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setNoAi(true);
        // GameTestHelper.spawn makes every mob persistent; start from a natural spawn instead.
        ((DespawnState) zombie).evileye_tweaks$forcePersistence(false);
        return zombie;
    }

    private static DespawnRecord record(Zombie zombie) {
        return ((DespawnState) zombie).evileye_tweaks$despawn();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void pickingUpNoLongerMakesAMobPersistent(GameTestHelper helper) {
        Zombie zombie = zombie(helper);
        check(!zombie.equipItemIfPossible(new ItemStack(Items.IRON_SWORD)).isEmpty(), "the zombie should take the sword");
        check(!zombie.isPersistenceRequired(), "a pick-up must not make it persistent");
        check(record(zombie).isPicked(EquipmentSlot.MAINHAND), "the slot is remembered");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void namedMobsStillBecomePersistent(GameTestHelper helper) {
        Zombie zombie = zombie(helper);
        zombie.setCustomName(Component.literal("Bob"));
        zombie.equipItemIfPossible(new ItemStack(Items.IRON_SWORD));
        check(zombie.isPersistenceRequired(), "a named mob keeps the vanilla rule");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void pickedUpItemsDropOnDespawn(GameTestHelper helper) {
        Zombie zombie = zombie(helper);
        zombie.equipItemIfPossible(new ItemStack(Items.IRON_SWORD));
        check(!MobDespawnHooks.keepOnDespawn(zombie), "nothing holds the zombie");
        check(zombie.getMainHandItem().isEmpty(), "the picked-up sword left its hand");
        boolean dropped = !helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(zombie.blockPosition()).inflate(2),
                e -> e.getItem().is(Items.IRON_SWORD)).isEmpty();
        check(dropped, "the sword should drop where the zombie despawns");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void spawnerMobsIgnorePersistenceRequestsUnlessNamed(GameTestHelper helper) {
        Zombie zombie = zombie(helper);
        NeoForge.EVENT_BUS.post(new FinalizeSpawnEvent(zombie, helper.getLevel(), zombie.getX(), zombie.getY(), zombie.getZ(),
                helper.getLevel().getCurrentDifficultyAt(zombie.blockPosition()), MobSpawnType.SPAWNER, null, null));
        check(record(zombie).fromSpawner(), "a spawner spawn is remembered");
        zombie.setPersistenceRequired();
        check(!zombie.isPersistenceRequired(), "a spawner mob stays despawnable");
        zombie.setCustomName(Component.literal("Kept"));
        zombie.setPersistenceRequired();
        check(zombie.isPersistenceRequired(), "a name tag still keeps it");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void trialSpawnerHoldsItsMobsUntilReleased(GameTestHelper helper) {
        BlockPos spawnerPos = new BlockPos(2, 1, 2);
        helper.setBlock(spawnerPos, Blocks.TRIAL_SPAWNER);
        Zombie zombie = zombie(helper);
        record(zombie).markFromTrialSpawner(helper.absolutePos(spawnerPos));
        TrialSpawnerBlockEntity spawner = (TrialSpawnerBlockEntity) helper.getBlockEntity(spawnerPos);
        ((TrialSpawnerDataAccessor) spawner.getTrialSpawner().getData()).evileye_tweaks$currentMobs().add(zombie.getUUID());
        check(MobDespawnHooks.keepOnDespawn(zombie), "a mob its trial spawner still counts is kept");
        ((TrialSpawnerDataAccessor) spawner.getTrialSpawner().getData()).evileye_tweaks$currentMobs().remove(zombie.getUUID());
        check(!MobDespawnHooks.keepOnDespawn(zombie), "once released it may despawn");
        check(record(zombie).releasedByTrialSpawner(), "and the release is remembered");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void endermenDropTheirBlockInsteadOfStaying(GameTestHelper helper) {
        EnderMan enderman = helper.spawn(EntityType.ENDERMAN, new BlockPos(1, 1, 1));
        enderman.setNoAi(true);
        enderman.setCarriedBlock(Blocks.GRASS_BLOCK.defaultBlockState());
        check(!enderman.requiresCustomPersistence(), "a carried block no longer pins the enderman");
        MobDespawnHooks.keepOnDespawn(enderman);
        check(enderman.getCarriedBlock() == null, "the block left its hands");
        boolean dropped = !helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(enderman.blockPosition()).inflate(3),
                e -> e.getItem().is(Items.GRASS_BLOCK)).isEmpty();
        check(dropped, "the carried block drops");
        enderman.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void letMeDespawnSavesKeepTheirBookkeeping(GameTestHelper helper) {
        Zombie zombie = zombie(helper);
        CompoundTag tag = new CompoundTag();
        zombie.saveWithoutId(tag);
        tag.putInt("almanac_picked_slots", 1 << EquipmentSlot.HEAD.ordinal());
        tag.putBoolean("letmedespawn_spawner", true);
        zombie.load(tag);
        check(record(zombie).isPicked(EquipmentSlot.HEAD) && record(zombie).fromSpawner(), "old keys convert on load");
        CompoundTag saved = new CompoundTag();
        zombie.saveWithoutId(saved);
        check(!saved.contains("almanac_picked_slots") && saved.contains(DespawnRecord.KEY), "saved in the owned format");
        zombie.discard();
        helper.succeed();
    }
}
