package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.config.DoorSettings;
import io.github.dirtyredz.evileyetweaks.doors.mixin.TrapDoorTypeAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.Optional;

/**
 * Decides which blocks take part, by block class: modded subclasses of the vanilla door, trapdoor and
 * fence-gate classes count; blocks that merely have an {@code OPEN} property do not.
 */
public final class DoorClassifier {
    private DoorClassifier() {
    }

    /** The family of a block by class, ignoring settings. */
    public static Optional<DoorCategory> category(Block block) {
        if (block instanceof DoorBlock) {
            return Optional.of(DoorCategory.DOOR);
        }
        if (block instanceof TrapDoorBlock) {
            return Optional.of(DoorCategory.TRAPDOOR);
        }
        if (block instanceof FenceGateBlock) {
            return Optional.of(DoorCategory.FENCE_GATE);
        }
        return Optional.empty();
    }

    public static boolean enabled(DoorCategory category, DoorSettings settings) {
        return switch (category) {
            case DOOR -> settings.doors();
            case TRAPDOOR -> settings.trapdoors();
            case FENCE_GATE -> settings.fenceGates();
        };
    }

    /** The block's family when that family is enabled and the block is not blacklisted. */
    public static Optional<DoorCategory> supported(BlockState state, DoorSettings settings) {
        if (!state.hasProperty(BlockStateProperties.OPEN)) {
            return Optional.empty();
        }
        Block block = state.getBlock();
        return category(block)
                .filter(category -> enabled(category, settings))
                .filter(category -> !blacklisted(block, settings));
    }

    private static boolean blacklisted(Block block, DoorSettings settings) {
        return !settings.blacklist().isEmpty()
                && settings.blacklist().contains(BuiltInRegistries.BLOCK.getKey(block).toString());
    }

    /** A door's upper half is normalized to its lower half; everything else is unchanged. */
    public static BlockPos normalize(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            return pos.below();
        }
        return pos.immutable();
    }

    /** {@code BlockSetType.canOpenByHand()} for doors and trapdoors (false for iron); gates open by hand. */
    public static boolean canOpenByHand(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof DoorBlock door) {
            return door.type().canOpenByHand();
        }
        if (block instanceof TrapDoorBlock trapdoor) {
            return ((TrapDoorTypeAccessor) trapdoor).evileye_tweaks$getType().canOpenByHand();
        }
        return true;
    }

    /** Describes a supported block as a sync seed, or empty when it does not take part. */
    public static Optional<DoorDescriptor> describe(BlockState state, BlockPos pos, DoorSettings settings) {
        return supported(state, settings).map(category -> new DoorDescriptor(
                category,
                state.getBlock().getName(),
                normalize(state, pos),
                category == DoorCategory.FENCE_GATE ? state.getValue(FenceGateBlock.FACING) : null,
                state.getValue(BlockStateProperties.OPEN)));
    }
}
