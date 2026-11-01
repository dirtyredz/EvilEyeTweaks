package io.github.dirtyredz.evileyetweaks.doors;

import java.util.HashSet;
import java.util.Set;

/**
 * Operation-scoped re-entry protection keyed by level. While one sync runs in a level, a nested sync in
 * the same level (for example a modded door whose state change triggers another interaction) is
 * refused; other levels are unaffected. A scope is always released by {@code close()}, so use it in
 * try-with-resources. Server-thread only.
 *
 * @param <K> the level key (a dimension key in production)
 */
public final class DoorOperationGuard<K> {
    private final Set<K> active = new HashSet<>();

    /** Enters an operation for {@code level}; check {@link Scope#entered()} before doing any work. */
    public Scope enter(K level) {
        return new Scope(level, active.add(level));
    }

    public boolean isActive(K level) {
        return active.contains(level);
    }

    /** Drops any state for an unloading level. */
    public void clear(K level) {
        active.remove(level);
    }

    /** One operation's hold on its level. */
    public final class Scope implements AutoCloseable {
        private final K level;
        private final boolean entered;

        private Scope(K level, boolean entered) {
            this.level = level;
            this.entered = entered;
        }

        /** {@code false} when another operation in the same level is already running. */
        public boolean entered() {
            return entered;
        }

        @Override
        public void close() {
            if (entered) {
                active.remove(level);
            }
        }
    }
}
