package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Applies the source's resulting {@code OPEN} value to one peer, per family:
 * <ul>
 *   <li>doors go through the virtual {@link DoorBlock#setOpen}, so subclasses keep their own behaviour and
 *       both halves update;</li>
 *   <li>trapdoors change {@code OPEN} with a client update (no extra neighbour update);</li>
 *   <li>fence gates change only when parallel or opposite to the source, and turn to face the same way.</li>
 * </ul>
 * Every other property (waterlogging, hinge, half, powered) is left as it was.
 */
public final class DoorMutationAdapter {
    /** Client update without re-rendering neighbours, as Double Doors does for trapdoors and gates. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE;

    private DoorMutationAdapter() {
    }

    /** @return whether the peer changed */
    public static boolean apply(ServerLevel level, BlockPos pos, BlockState state, DoorCategory category,
                                DoorDescriptor source, boolean open, @Nullable Entity cause) {
        if (!state.hasProperty(BlockStateProperties.OPEN)) {
            return false;
        }
        return switch (category) {
            case DOOR -> door(level, pos, state, open, cause);
            case TRAPDOOR -> trapdoor(level, pos, state, open);
            case FENCE_GATE -> gate(level, pos, state, source.facing(), open);
        };
    }

    private static boolean door(ServerLevel level, BlockPos pos, BlockState state, boolean open, @Nullable Entity cause) {
        if (!(state.getBlock() instanceof DoorBlock door) || state.getValue(DoorBlock.OPEN) == open) {
            return false;
        }
        door.setOpen(cause, level, state, pos, open);
        return true;
    }

    private static boolean trapdoor(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
        if (state.getValue(BlockStateProperties.OPEN) == open) {
            return false;
        }
        level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), FLAGS);
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return true;
    }

    private static boolean gate(ServerLevel level, BlockPos pos, BlockState state, @Nullable Direction sourceFacing,
                                boolean open) {
        if (sourceFacing == null || !state.hasProperty(FenceGateBlock.FACING)) {
            return false;
        }
        Direction facing = state.getValue(FenceGateBlock.FACING);
        if (facing != sourceFacing && facing != sourceFacing.getOpposite()) {
            return false;
        }
        BlockState next = state.setValue(FenceGateBlock.OPEN, open).setValue(FenceGateBlock.FACING, sourceFacing);
        if (next == state) {
            return false;
        }
        level.setBlock(pos, next, FLAGS);
        return true;
    }
}
