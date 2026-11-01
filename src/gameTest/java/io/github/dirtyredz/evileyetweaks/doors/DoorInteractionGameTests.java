package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.DoorSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.door;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.doublePair;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.floor;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.gate;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.open;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.state;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.trapdoor;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.use;

/** Real hand interactions through {@code useWithoutItem}: doors, categories, crouch and state preservation. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DoorInteractionGameTests {
    private static final String ALL_FAMILIES = "evileye_tweaks_doors_all_families";
    private static final BlockPos LEFT = new BlockPos(3, 1, 4);
    private static final BlockPos RIGHT = new BlockPos(4, 1, 4);

    private DoorInteractionGameTests() {
    }

    @GameTest(template = PLOT)
    public static void pairedWoodenDoorsOpenAndCloseTogether(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        ServerPlayer player = player(helper, "pair");
        check(use(helper, player, LEFT).consumesAction(), "the click should open the door");
        check(open(helper, LEFT) && open(helper, RIGHT), "both doors should open");
        check(open(helper, RIGHT.above()), "the peer's upper half should follow");
        use(helper, player, LEFT);
        check(!open(helper, LEFT) && !open(helper, RIGHT), "both doors should close");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void upperHalfClickSyncsLikeTheLowerHalf(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        use(helper, player(helper, "upper"), RIGHT.above());
        check(open(helper, LEFT) && open(helper, RIGHT), "an upper-half click should open both doors");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void peersKeepFacingAndHinge(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        use(helper, player(helper, "props"), LEFT);
        BlockState peer = state(helper, RIGHT);
        check(peer.getValue(DoorBlock.FACING) == Direction.NORTH, "peer facing changed");
        check(peer.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT, "peer hinge changed");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void chainsAndDiagonalsFollow(GameTestHelper helper) {
        floor(helper);
        BlockPos[] doors = {new BlockPos(1, 1, 4), new BlockPos(2, 1, 4), new BlockPos(3, 1, 4), new BlockPos(4, 1, 5)};
        for (BlockPos pos : doors) {
            door(helper, pos, Blocks.OAK_DOOR, Direction.NORTH, DoorHingeSide.LEFT, false);
        }
        use(helper, player(helper, "chain"), doors[0]);
        for (BlockPos pos : doors) {
            check(open(helper, pos), "door at " + pos + " should be open");
        }
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void differentDoorKindsDoNotSync(GameTestHelper helper) {
        floor(helper);
        door(helper, LEFT, Blocks.OAK_DOOR, Direction.NORTH, DoorHingeSide.LEFT, false);
        door(helper, RIGHT, Blocks.SPRUCE_DOOR, Direction.NORTH, DoorHingeSide.RIGHT, false);
        use(helper, player(helper, "kinds"), LEFT);
        check(open(helper, LEFT) && !open(helper, RIGHT), "a spruce door must not follow an oak door");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void peersTakeTheSourceStateRatherThanToggling(GameTestHelper helper) {
        floor(helper);
        door(helper, LEFT, Blocks.OAK_DOOR, Direction.NORTH, DoorHingeSide.LEFT, false);
        door(helper, RIGHT, Blocks.OAK_DOOR, Direction.NORTH, DoorHingeSide.RIGHT, true);
        ServerPlayer player = player(helper, "opposite");
        use(helper, player, LEFT);
        check(open(helper, LEFT) && open(helper, RIGHT), "an already-open peer must stay open");
        use(helper, player, LEFT);
        check(!open(helper, LEFT) && !open(helper, RIGHT), "both should close together");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void repeatedClicksStayInStep(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        ServerPlayer player = player(helper, "repeat");
        for (int i = 0; i < 5; i++) {
            use(helper, player, i % 2 == 0 ? LEFT : RIGHT);
            check(open(helper, LEFT) == open(helper, RIGHT), "doors out of step after click " + i);
        }
        check(open(helper, LEFT), "five clicks should leave the pair open");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void ironDoorsStayManuallyInoperable(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.IRON_DOOR);
        InteractionResult result = use(helper, player(helper, "iron"), LEFT);
        check(!result.consumesAction(), "an iron door must not open by hand");
        check(!open(helper, LEFT) && !open(helper, RIGHT), "iron doors must stay closed");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void crouchingOpensOnlyTheClickedDoor(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        ServerPlayer player = player(helper, "crouch");
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        use(helper, player, LEFT);
        player.setShiftKeyDown(false);
        player.setPose(Pose.STANDING);
        check(open(helper, LEFT) && !open(helper, RIGHT), "crouch should bypass the sync");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void gatesAndTrapdoorsAreOffByDefault(GameTestHelper helper) {
        floor(helper);
        gate(helper, new BlockPos(2, 1, 2), Direction.NORTH);
        gate(helper, new BlockPos(3, 1, 2), Direction.NORTH);
        trapdoor(helper, new BlockPos(2, 1, 6), Blocks.OAK_TRAPDOOR, false);
        trapdoor(helper, new BlockPos(3, 1, 6), Blocks.OAK_TRAPDOOR, false);
        ServerPlayer player = player(helper, "defaults");
        use(helper, player, new BlockPos(2, 1, 2));
        use(helper, player, new BlockPos(2, 1, 6));
        check(open(helper, new BlockPos(2, 1, 2)) && !open(helper, new BlockPos(3, 1, 2)), "gates must not sync by default");
        check(open(helper, new BlockPos(2, 1, 6)) && !open(helper, new BlockPos(3, 1, 6)), "trapdoors must not sync by default");
        helper.succeed();
    }

    @BeforeBatch(batch = ALL_FAMILIES)
    public static void enableAllFamilies(ServerLevel level) {
        TweaksConfig.applyDoors(DoorSettings.DEFAULT.withFenceGates(true).withTrapdoors(true)
                .withBlacklist(Set.of("minecraft:spruce_door")));
    }

    @AfterBatch(batch = ALL_FAMILIES)
    public static void restoreSettings(ServerLevel level) {
        TweaksConfig.reload();
    }

    @GameTest(template = PLOT, batch = ALL_FAMILIES)
    public static void gatesSyncOnlyWhenParallelAndTurnToMatch(GameTestHelper helper) {
        floor(helper);
        BlockPos source = new BlockPos(2, 1, 2);
        BlockPos opposite = new BlockPos(3, 1, 2);
        BlockPos perpendicular = new BlockPos(4, 1, 2);
        BlockPos beyond = new BlockPos(5, 1, 2);
        gate(helper, source, Direction.NORTH);
        gate(helper, opposite, Direction.SOUTH);
        gate(helper, perpendicular, Direction.EAST);
        gate(helper, beyond, Direction.NORTH);
        use(helper, player(helper, "gates"), source);
        Direction facing = state(helper, source).getValue(FenceGateBlock.FACING);
        check(open(helper, source), "the used gate should open");
        check(open(helper, opposite) && state(helper, opposite).getValue(FenceGateBlock.FACING) == facing,
                "an opposite gate should open and face the source's way");
        check(!open(helper, perpendicular) && state(helper, perpendicular).getValue(FenceGateBlock.FACING) == Direction.EAST,
                "a perpendicular gate must not change");
        check(open(helper, beyond), "a perpendicular gate still connects the chain");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = ALL_FAMILIES)
    public static void trapdoorsSyncAndKeepWaterlogging(GameTestHelper helper) {
        floor(helper);
        BlockPos source = new BlockPos(2, 1, 6);
        BlockPos wet = new BlockPos(3, 1, 6);
        BlockPos above = new BlockPos(4, 2, 6);
        trapdoor(helper, source, Blocks.OAK_TRAPDOOR, false);
        trapdoor(helper, wet, Blocks.OAK_TRAPDOOR, true);
        trapdoor(helper, above, Blocks.OAK_TRAPDOOR, false);
        use(helper, player(helper, "trapdoors"), source);
        check(open(helper, source) && open(helper, wet), "trapdoors should open together");
        check(state(helper, wet).getValue(BlockStateProperties.WATERLOGGED), "waterlogging must be preserved");
        check(open(helper, above), "trapdoors connect through the full 26-block neighbourhood");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = ALL_FAMILIES)
    public static void ironTrapdoorsStayManuallyInoperable(GameTestHelper helper) {
        floor(helper);
        trapdoor(helper, new BlockPos(2, 1, 6), Blocks.IRON_TRAPDOOR, false);
        trapdoor(helper, new BlockPos(3, 1, 6), Blocks.IRON_TRAPDOOR, false);
        use(helper, player(helper, "irontrap"), new BlockPos(2, 1, 6));
        check(!open(helper, new BlockPos(2, 1, 6)) && !open(helper, new BlockPos(3, 1, 6)), "iron trapdoors stay shut");
        helper.succeed();
    }

    @GameTest(template = PLOT, batch = ALL_FAMILIES)
    public static void blacklistedDoorsDoNotSync(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.SPRUCE_DOOR);
        use(helper, player(helper, "blacklist"), LEFT);
        check(open(helper, LEFT) && !open(helper, RIGHT), "a blacklisted door must not sync");
        helper.succeed();
    }
}
