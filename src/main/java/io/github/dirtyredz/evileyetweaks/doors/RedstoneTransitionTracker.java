package io.github.dirtyredz.evileyetweaks.doors;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Level-scoped record of power sources that have propagated an "on" state, so each source propagates
 * once per on/off transition however many neighbour notifications it emits. A source only propagates
 * "off" after it propagated "on" (a lever that was already on before a restart closes nothing), which
 * matches Double Doors. Entries exist only for sources next to a supported door and are removed on
 * release, on {@link #forget} and on level unload. Server-thread only.
 *
 * @param <K> the level key (a dimension key in production)
 */
public final class RedstoneTransitionTracker<K> {
    private final Map<K, Set<Long>> poweredSources = new HashMap<>();

    /**
     * Records a notification from the source at {@code pos} and reports whether it is a new transition
     * that should propagate.
     */
    public boolean transition(K level, long pos, boolean powered) {
        if (powered) {
            return poweredSources.computeIfAbsent(level, key -> new HashSet<>()).add(pos);
        }
        return forget(level, pos);
    }

    /** Removes the source; returns whether it was recorded as powered. */
    public boolean forget(K level, long pos) {
        Set<Long> sources = poweredSources.get(level);
        if (sources == null) {
            return false;
        }
        boolean removed = sources.remove(pos);
        if (sources.isEmpty()) {
            poweredSources.remove(level);
        }
        return removed;
    }

    public void clear(K level) {
        poweredSources.remove(level);
    }

    public int size(K level) {
        Set<Long> sources = poweredSources.get(level);
        return sources == null ? 0 : sources.size();
    }
}
