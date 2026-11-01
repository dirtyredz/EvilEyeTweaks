package io.github.dirtyredz.evileyetweaks.world;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.TreeSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.world.trees.LeafDecayScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.plotFloor;

/** Real player breaks through the game mode: whole trees, tool wear, crouching, limits and leaf decay. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TreeFellingGameTests {
    private static final String BATCH = "evileye_tweaks_trees";
    private static final String SMALL_BATCH = "evileye_tweaks_trees_small";
    private static final BlockPos BASE = new BlockPos(4, 1, 4);

    private TreeFellingGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void defaults(ServerLevel level) {
        TweaksConfig.applyTree(TreeSettings.DEFAULT);
    }

    @BeforeBatch(batch = SMALL_BATCH)
    public static void smallLimit(ServerLevel level) {
        TweaksConfig.applyTree(TreeSettings.DEFAULT.withMaxTreeSize(1));
    }

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        TweaksConfig.reload();
    }

    @AfterBatch(batch = SMALL_BATCH)
    public static void restoreSmall(ServerLevel level) {
        TweaksConfig.reload();
    }

    /** Three oak logs with five leaves around and above the top one. */
    private static List<BlockPos> tree(GameTestHelper helper) {
        plotFloor(helper);
        for (int y = 0; y < 3; y++) {
            helper.setBlock(BASE.above(y), Blocks.OAK_LOG);
        }
        BlockPos top = BASE.above(2);
        List<BlockPos> leaves = List.of(top.north(), top.south(), top.east(), top.west(), top.above());
        leaves.forEach(pos -> helper.setBlock(pos, Blocks.OAK_LEAVES));
        return leaves;
    }

    private static ServerPlayer lumberjack(GameTestHelper helper, String name, ItemStack tool) {
        ServerPlayer player = player(helper, name);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        return player;
    }

    private static boolean breakLog(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        return player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    private static int logsAt(GameTestHelper helper) {
        int logs = 0;
        for (int y = 0; y < 3; y++) {
            if (helper.getBlockState(BASE.above(y)).is(Blocks.OAK_LOG)) {
                logs++;
            }
        }
        return logs;
    }

    private static int droppedLogs(GameTestHelper helper) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(10);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.OAK_LOG)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void axeFellsTheWholeTreeWithOneWearPerLog(GameTestHelper helper) {
        tree(helper);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        ServerPlayer player = lumberjack(helper, "fell", axe);
        check(breakLog(helper, player, BASE), "the bottom log should break");
        check(logsAt(helper) == 0, "every log should be gone, " + logsAt(helper) + " left");
        check(droppedLogs(helper) == 3, "three logs should drop, got " + droppedLogs(helper));
        check(axe.getDamageValue() == 2, "three logs wear the axe by two (one less than the logs, as FallingTree), got " + axe.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void crouchingBreaksOneLog(GameTestHelper helper) {
        tree(helper);
        ServerPlayer player = lumberjack(helper, "crouch", new ItemStack(Items.IRON_AXE));
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        breakLog(helper, player, BASE);
        check(logsAt(helper) == 2, "crouching should break only the clicked log");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void noAxeNoFelling(GameTestHelper helper) {
        tree(helper);
        breakLog(helper, lumberjack(helper, "pickaxe", new ItemStack(Items.IRON_PICKAXE)), BASE);
        check(logsAt(helper) == 2, "a pickaxe should break only the clicked log");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void logsWithoutLeavesAreNotATree(GameTestHelper helper) {
        plotFloor(helper);
        for (int y = 0; y < 3; y++) {
            helper.setBlock(BASE.above(y), Blocks.OAK_LOG);
        }
        breakLog(helper, lumberjack(helper, "pillar", new ItemStack(Items.IRON_AXE)), BASE);
        check(logsAt(helper) == 2, "a bare log pillar (a building) must not be felled");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH)
    public static void otherWoodIsLeftStanding(GameTestHelper helper) {
        tree(helper);
        helper.setBlock(BASE.above(1).east(), Blocks.SPRUCE_LOG);
        breakLog(helper, lumberjack(helper, "mixed", new ItemStack(Items.IRON_AXE)), BASE);
        check(logsAt(helper) == 0, "the oak should be felled");
        check(helper.getBlockState(BASE.above(1).east()).is(Blocks.SPRUCE_LOG), "a touching spruce log stays");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = BATCH, timeoutTicks = 200)
    public static void leavesDecayWithinSecondsAfterFelling(GameTestHelper helper) {
        List<BlockPos> leaves = tree(helper);
        helper.runAfterDelay(2, () -> {
            breakLog(helper, lumberjack(helper, "decay", new ItemStack(Items.IRON_AXE)), BASE);
            check(LeafDecayScheduler.pending(helper.getLevel()) > 0, "leaves beside the felled logs should be scheduled");
            helper.succeedWhen(() -> {
                for (BlockPos pos : leaves) {
                    helper.assertBlockNotPresent(Blocks.OAK_LEAVES, pos);
                }
            });
        });
    }

    @GameTest(template = PLOT, batch = SMALL_BATCH)
    public static void treesOverTheSizeLimitAreNotFelled(GameTestHelper helper) {
        tree(helper);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        breakLog(helper, lumberjack(helper, "limit", axe), BASE);
        check(logsAt(helper) == 2, "a tree over the size limit should lose only the clicked log");
        check(axe.getDamageValue() == 1, "only vanilla's one point of wear, got " + axe.getDamageValue());
        helper.succeed();
    }
}
