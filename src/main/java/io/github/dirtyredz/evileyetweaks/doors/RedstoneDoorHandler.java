package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.config.DoorSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.Optional;

/**
 * Pressure plates (including weighted ones), buttons and levers: when one turns on or off next to a
 * supported block, that block's peers follow (vanilla already moves the powered block itself).
 * Wires, observers and other circuits are deliberately not handled.
 *
 * <p>The source's first eligible neighbour is the seed: the six orthogonal neighbours first, then the
 * surrounding cube. Transitions are tracked per level so repeated notifications propagate once.
 */
public final class RedstoneDoorHandler {
    private static final Direction[] ORTHOGONAL = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN};
    private static final RedstoneTransitionTracker<ResourceKey<Level>> TRACKER = new RedstoneTransitionTracker<>();

    private RedstoneDoorHandler() {
    }

    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Optional<Boolean> powered = sourcePower(event.getState());
        if (powered.isEmpty()) {
            return;
        }
        BlockPos source = event.getPos().immutable();
        ResourceKey<Level> key = level.dimension();
        Optional<BlockPos> seed = findSeed(level, source, TweaksConfig.doors());
        if (seed.isEmpty()) {
            TRACKER.forget(key, source.asLong());
            return;
        }
        if (TRACKER.transition(key, source.asLong(), powered.get())) {
            DoorPropagationService.propagate(level, seed.get(), powered.get(), null);
        }
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            TRACKER.clear(level.dimension());
            DoorPropagationService.clear(level.dimension());
        }
    }

    /** The power state of a supported source, or empty for every other block. */
    static Optional<Boolean> sourcePower(BlockState state) {
        Block block = state.getBlock();
        boolean source = block instanceof BasePressurePlateBlock || block instanceof ButtonBlock || block instanceof LeverBlock;
        if (!source) {
            return Optional.empty();
        }
        if (state.hasProperty(BlockStateProperties.POWERED)) {
            return Optional.of(state.getValue(BlockStateProperties.POWERED));
        }
        if (state.hasProperty(BlockStateProperties.POWER)) {
            return Optional.of(state.getValue(BlockStateProperties.POWER) > 0);
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> findSeed(ServerLevel level, BlockPos source, DoorSettings settings) {
        for (Direction direction : ORTHOGONAL) {
            BlockPos candidate = source.relative(direction);
            if (eligible(level, candidate, settings)) {
                return Optional.of(candidate);
            }
        }
        for (BlockPos candidate : BlockPos.betweenClosed(source.offset(-1, -1, -1), source.offset(1, 1, 1))) {
            if (!candidate.equals(source) && eligible(level, candidate, settings)) {
                return Optional.of(candidate.immutable());
            }
        }
        return Optional.empty();
    }

    private static boolean eligible(ServerLevel level, BlockPos pos, DoorSettings settings) {
        return level.isLoaded(pos) && DoorClassifier.supported(level.getBlockState(pos), settings).isPresent();
    }
}
