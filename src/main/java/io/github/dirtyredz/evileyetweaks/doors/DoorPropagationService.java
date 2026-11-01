package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.config.DoorSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads the loaded world around a seed and applies the seed's resulting state to its peers. The single
 * entry point for manual, villager and redstone syncs. Never loads chunks: unloaded positions are not
 * members.
 */
public final class DoorPropagationService {
    private static final DoorOperationGuard<ResourceKey<Level>> GUARD = new DoorOperationGuard<>();

    private DoorPropagationService() {
    }

    /**
     * Sets every peer of the supported block at {@code pos} to {@code open}. The seed itself is never
     * changed here (the interaction, villager or redstone already handled it).
     *
     * @return how many peers changed
     */
    public static int propagate(ServerLevel level, BlockPos pos, boolean open, @Nullable Entity cause) {
        DoorSettings settings = TweaksConfig.doors();
        Optional<DoorDescriptor> described = DoorClassifier.describe(level.getBlockState(pos), pos, settings);
        if (described.isEmpty()) {
            return 0;
        }
        DoorDescriptor seed = described.get();
        try (DoorOperationGuard<ResourceKey<Level>>.Scope scope = GUARD.enter(level.dimension())) {
            if (!scope.entered()) {
                return 0;
            }
            Map<Block, Boolean> matches = new HashMap<>();
            List<BlockPos> peers = DoorGraphPolicy.collect(seed.pos(), seed.category().verticalReach(),
                    settings.radius(), settings.recursive(),
                    candidate -> level.isLoaded(candidate) && matches(level.getBlockState(candidate), seed, settings, matches));
            int changed = 0;
            for (BlockPos peer : peers) {
                BlockState state = level.getBlockState(peer);
                Optional<DoorCategory> category = DoorClassifier.supported(state, settings);
                if (category.isPresent()
                        && DoorMutationAdapter.apply(level, peer, state, category.get(), seed, open, cause)) {
                    changed++;
                }
            }
            return changed;
        }
    }

    /** A supported block whose display name equals the seed's; the answer is cached per block. */
    private static boolean matches(BlockState state, DoorDescriptor seed, DoorSettings settings, Map<Block, Boolean> cache) {
        return cache.computeIfAbsent(state.getBlock(), block ->
                DoorClassifier.supported(state, settings).isPresent() && block.getName().equals(seed.matchKey()));
    }

    /** Drops operation state for an unloading level. */
    public static void clear(ResourceKey<Level> level) {
        GUARD.clear(level);
    }
}
