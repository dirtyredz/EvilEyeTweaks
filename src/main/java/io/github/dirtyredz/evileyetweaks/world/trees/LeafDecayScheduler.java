package io.github.dirtyredz.evileyetweaks.world.trees;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Fast leaf decay (FallingTree's leaf breaking): when a block turns to air, the loaded leaves beside it
 * get their scheduled tick and, if they randomly tick, a random tick about five ticks later, instead of
 * waiting for vanilla's random ticks. Leaves that decay turn to air too, so the check spreads through the
 * canopy; persistent leaves never decay (vanilla rule). Work is per changed block, kept per level, and
 * dropped when the level unloads.
 */
public final class LeafDecayScheduler {
    /** Ticks a leaf waits before being checked (FallingTree waited 4 countdown ticks plus the check tick). */
    static final int DELAY = 4;
    private static final Map<ResourceKey<Level>, Long2IntOpenHashMap> PENDING = new HashMap<>();

    private LeafDecayScheduler() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BlockEvent.NeighborNotifyEvent.class, LeafDecayScheduler::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(LevelTickEvent.Post.class, LeafDecayScheduler::onLevelTick);
        NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, event -> {
            if (event.getLevel() instanceof ServerLevel level) {
                PENDING.remove(level.dimension());
            }
        });
    }

    private static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!event.getState().isAir() || !(event.getLevel() instanceof ServerLevel level)
                || !TweaksConfig.trees().fastLeafDecay()) {
            return;
        }
        for (Direction side : event.getNotifiedSides()) {
            BlockPos pos = event.getPos().relative(side);
            if (level.isLoaded(pos) && level.getBlockState(pos).is(BlockTags.LEAVES)) {
                PENDING.computeIfAbsent(level.dimension(), key -> new Long2IntOpenHashMap()).putIfAbsent(pos.asLong(), DELAY);
            }
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Long2IntOpenHashMap pending = PENDING.get(level.dimension());
        if (pending == null || pending.isEmpty()) {
            return;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        long[] due = new long[pending.size()];
        int dueCount = 0;
        for (ObjectIterator<Long2IntMap.Entry> it = pending.long2IntEntrySet().fastIterator(); it.hasNext(); ) {
            Long2IntMap.Entry entry = it.next();
            if (entry.getIntValue() > 0) {
                entry.setValue(entry.getIntValue() - 1);
            } else {
                due[dueCount++] = entry.getLongKey();
                it.remove();
            }
        }
        for (int i = 0; i < dueCount; i++) {
            cursor.set(due[i]);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            BlockPos pos = cursor.immutable();
            BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.LEAVES)) {
                continue;
            }
            state.tick(level, pos, level.getRandom());
            if (state.isRandomlyTicking()) {
                state.randomTick(level, pos, level.getRandom());
            }
        }
    }

    /** Leaves waiting in a level (GameTests). */
    public static int pending(ServerLevel level) {
        Long2IntOpenHashMap pending = PENDING.get(level.dimension());
        return pending == null ? 0 : pending.size();
    }
}
