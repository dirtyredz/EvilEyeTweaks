package io.github.dirtyredz.evileyetweaks.entity;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.ExperienceSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.experience.ClumpedOrb;
import io.github.dirtyredz.evileyetweaks.entity.experience.OrbValues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/** Real orbs: clumping any values, one-touch pick-up, Mending per original orb, and Clumps saves. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExperienceClumpGameTests {
    private static final String BATCH = "evileye_tweaks_experience";
    private static final String OFF = "evileye_tweaks_experience_off";

    private ExperienceClumpGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void on(ServerLevel level) {
        TweaksConfig.applyExperience(new ExperienceSettings(true));
    }

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        TweaksConfig.reload();
    }

    @BeforeBatch(batch = OFF)
    public static void off(ServerLevel level) {
        TweaksConfig.applyExperience(new ExperienceSettings(false));
    }

    @AfterBatch(batch = OFF)
    public static void restoreOff(ServerLevel level) {
        TweaksConfig.reload();
    }

    private static List<ExperienceOrb> orbs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(4));
    }

    private static Vec3 spot(GameTestHelper helper) {
        return Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void differentValuesClumpIntoOneOrb(GameTestHelper helper) {
        ExperienceOrb.award(helper.getLevel(), spot(helper), 7);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        List<ExperienceOrb> orbs = orbs(helper);
        check(orbs.size() == 1, "orbs of different values should clump, got " + orbs.size());
        OrbValues values = ((ClumpedOrb) orbs.getFirst()).evileye_tweaks$values();
        check(values.total() == 10 && orbs.getFirst().getValue() == 10, "the clump holds 10 experience: " + values);
        check(values.orbCount() == 2, "and remembers both original orbs: " + values);
        orbs.forEach(ExperienceOrb::discard);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void oneTouchAbsorbsTheWholeClump(GameTestHelper helper) {
        ExperienceOrb.award(helper.getLevel(), spot(helper), 7);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        ServerPlayer player = player(helper, "xp_touch");
        player.takeXpDelay = 2;
        int before = player.totalExperience;
        ExperienceOrb orb = orbs(helper).getFirst();
        orb.playerTouch(player);
        check(player.totalExperience - before == 13, "all 13 experience at once, got " + (player.totalExperience - before));
        check(orb.isRemoved(), "the clump is used up");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void mendingRepairsPerOriginalOrb(GameTestHelper helper) {
        ServerPlayer player = player(helper, "xp_mending");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING), 1);
        pick.setDamageValue(10);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        int before = player.totalExperience;
        orbs(helper).getFirst().playerTouch(player);
        // Orb 1 repairs 6 of 10; orb 2 repairs the last 4 with 2 points and leaves 1.
        check(pick.getDamageValue() == 0, "the pickaxe should be fully repaired, damage " + pick.getDamageValue());
        check(player.totalExperience - before == 1, "one point left over, got " + (player.totalExperience - before));
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void clumpsSavesLoadWithTheirTrueTotal(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:experience_orb");
        Vec3 at = spot(helper);
        ListTag pos = new ListTag();
        pos.add(DoubleTag.valueOf(at.x));
        pos.add(DoubleTag.valueOf(at.y));
        pos.add(DoubleTag.valueOf(at.z));
        tag.put("Pos", pos);
        tag.putShort("Value", (short) 13);
        tag.putInt("Count", 3);
        CompoundTag map = new CompoundTag();
        map.putInt("3", 2);
        map.putInt("7", 1);
        tag.put("clumpedMap", map);
        ExperienceOrb orb = (ExperienceOrb) EntityType.loadEntityRecursive(tag, helper.getLevel(), e -> e);
        check(orb != null, "the saved orb should load");
        check(orb.getValue() == 13, "a Clumps orb holds 13 (vanilla would read 13 x 3), got " + orb.getValue());
        CompoundTag saved = new CompoundTag();
        orb.saveWithoutId(saved);
        check(!saved.contains("clumpedMap") && saved.contains("evileye_tweaks:orb_values"), "saved again in the owned format");
        ServerPlayer player = player(helper, "xp_legacy");
        int before = player.totalExperience;
        orb.playerTouch(player);
        check(player.totalExperience - before == 13, "picking it up gives 13, got " + (player.totalExperience - before));
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = OFF)
    public static void vanillaKeepsDifferentValuesApart(GameTestHelper helper) {
        ExperienceOrb.award(helper.getLevel(), spot(helper), 7);
        ExperienceOrb.award(helper.getLevel(), spot(helper), 3);
        List<ExperienceOrb> orbs = orbs(helper);
        check(orbs.size() == 2, "with clumping off, different values stay separate, got " + orbs.size());
        orbs.forEach(ExperienceOrb::discard);
        helper.succeed();
    }
}
