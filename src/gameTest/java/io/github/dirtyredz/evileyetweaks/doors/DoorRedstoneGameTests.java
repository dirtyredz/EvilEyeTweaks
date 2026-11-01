package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.doublePair;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.floor;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.open;

/**
 * Levers, buttons and pressure plates next to one door of a pair: vanilla moves that door, the peer
 * follows on each transition. Repeated notifications do not re-propagate, and power sources outside the
 * upstream scope (a redstone block) only move what vanilla moves.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DoorRedstoneGameTests {
    private static final BlockPos LEFT = new BlockPos(3, 1, 4);
    private static final BlockPos RIGHT = new BlockPos(4, 1, 4);
    /** West of the left door: powers only the left door. */
    private static final BlockPos SOURCE = new BlockPos(2, 1, 4);
    /** East of the right door: powers only the right door. */
    private static final BlockPos OTHER_SOURCE = new BlockPos(5, 1, 4);

    private DoorRedstoneGameTests() {
    }

    private static void layout(GameTestHelper helper) {
        floor(helper);
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
    }

    private static BlockState floorLever() {
        return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR)
                .setValue(LeverBlock.FACING, Direction.NORTH);
    }

    private static boolean both(GameTestHelper helper, boolean open) {
        return open(helper, LEFT) == open && open(helper, RIGHT) == open;
    }

    @GameTest(template = PLOT)
    public static void leverOpensAndClosesThePair(GameTestHelper helper) {
        layout(helper);
        helper.setBlock(SOURCE, floorLever());
        helper.pullLever(SOURCE);
        check(both(helper, true), "lever on: both doors should be open");
        helper.pullLever(SOURCE);
        check(both(helper, false), "lever off: both doors should be closed");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void buttonPressAndReleaseFollow(GameTestHelper helper) {
        layout(helper);
        helper.setBlock(SOURCE, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR));
        helper.startSequence()
                .thenExecute(() -> helper.pressButton(SOURCE))
                .thenWaitUntil(() -> check(both(helper, true), "button pressed: both doors should be open"))
                .thenWaitUntil(() -> check(both(helper, false), "button released: both doors should be closed"))
                .thenSucceed();
    }

    @GameTest(template = PLOT)
    public static void pressurePlatesFollow(GameTestHelper helper) {
        layout(helper);
        BlockState plate = Blocks.OAK_PRESSURE_PLATE.defaultBlockState();
        helper.setBlock(SOURCE, plate.setValue(BlockStateProperties.POWERED, true));
        check(both(helper, true), "plate pressed: both doors should be open");
        helper.setBlock(SOURCE, plate.setValue(BlockStateProperties.POWERED, false));
        check(both(helper, false), "plate released: both doors should be closed");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void weightedPressurePlatesFollow(GameTestHelper helper) {
        layout(helper);
        BlockState plate = Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
        helper.setBlock(SOURCE, plate.setValue(BlockStateProperties.POWER, 5));
        check(both(helper, true), "weighted plate pressed: both doors should be open");
        helper.setBlock(SOURCE, plate.setValue(BlockStateProperties.POWER, 0));
        check(both(helper, false), "weighted plate released: both doors should be closed");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void repeatedNotificationsDoNotRepropagate(GameTestHelper helper) {
        layout(helper);
        helper.setBlock(SOURCE, floorLever());
        helper.pullLever(SOURCE);
        check(both(helper, true), "lever on: both doors should be open");
        // Close the peer by hand-free means, then replay the lever's neighbour notification.
        BlockPos right = helper.absolutePos(RIGHT);
        BlockState peer = helper.getLevel().getBlockState(right);
        helper.getLevel().setBlock(right, peer.setValue(BlockStateProperties.OPEN, false), 10);
        BlockPos lever = helper.absolutePos(SOURCE);
        helper.getLevel().updateNeighborsAt(lever, Blocks.LEVER);
        check(!open(helper, RIGHT), "a repeated on-notification must not reopen the peer");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void multipleSourcesEachDriveThePair(GameTestHelper helper) {
        layout(helper);
        helper.setBlock(SOURCE, floorLever());
        helper.setBlock(OTHER_SOURCE, floorLever());
        helper.pullLever(SOURCE);
        check(both(helper, true), "first lever on");
        helper.pullLever(SOURCE);
        check(both(helper, false), "first lever off");
        helper.pullLever(OTHER_SOURCE);
        check(both(helper, true), "second lever on");
        helper.pullLever(OTHER_SOURCE);
        check(both(helper, false), "second lever off");
        helper.succeed();
    }

    @GameTest(template = PLOT)
    public static void otherPowerSourcesAreNotSynchronized(GameTestHelper helper) {
        layout(helper);
        helper.setBlock(SOURCE, Blocks.REDSTONE_BLOCK);
        check(open(helper, LEFT), "vanilla opens the powered door");
        check(!open(helper, RIGHT), "a redstone block is outside the sync scope");
        helper.succeed();
    }
}
