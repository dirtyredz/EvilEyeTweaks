package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Builds door layouts in the 9x5x9 plot (stone floor at y = 0) and drives real interactions. */
final class DoorFixtures {
    private DoorFixtures() {
    }

    static void floor(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    static void door(GameTestHelper helper, BlockPos lower, Block block, Direction facing, DoorHingeSide hinge, boolean open) {
        BlockState state = block.defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.OPEN, open)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(lower, state);
        helper.setBlock(lower.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** A closed double door: left hinge at {@code left}, right hinge one block east. */
    static void doublePair(GameTestHelper helper, BlockPos left, Block block) {
        door(helper, left, block, Direction.NORTH, DoorHingeSide.LEFT, false);
        door(helper, left.east(), block, Direction.NORTH, DoorHingeSide.RIGHT, false);
    }

    static void gate(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, facing));
    }

    static void trapdoor(GameTestHelper helper, BlockPos pos, Block block, boolean waterlogged) {
        helper.setBlock(pos, block.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, Direction.NORTH)
                .setValue(TrapDoorBlock.HALF, Half.BOTTOM)
                .setValue(BlockStateProperties.WATERLOGGED, waterlogged));
    }

    static BlockState state(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos);
    }

    static boolean open(GameTestHelper helper, BlockPos pos) {
        return state(helper, pos).getValue(BlockStateProperties.OPEN);
    }

    /** A real hand interaction through {@code BlockState.useWithoutItem}, the path the mixin observes. */
    static InteractionResult use(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        return state.useWithoutItem(helper.getLevel(), player, hit);
    }
}
