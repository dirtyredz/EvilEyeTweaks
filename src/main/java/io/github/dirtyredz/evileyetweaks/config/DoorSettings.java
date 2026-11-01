package io.github.dirtyredz.evileyetweaks.config;

import java.util.Set;

/**
 * Validated door-sync switches. Defaults match Double Doors 7.5: doors on, fence gates and trapdoors off,
 * recursive chaining on, chain radius 10, empty blacklist.
 *
 * @param doors      sync {@code DoorBlock}s
 * @param fenceGates sync {@code FenceGateBlock}s
 * @param trapdoors  sync {@code TrapDoorBlock}s
 * @param recursive  follow chains of matching blocks rather than only the seed's direct neighbours
 * @param radius     chained blocks must be strictly closer than this (Euclidean) to the seed
 * @param blacklist  block registry ids ({@code namespace:path}) that never sync
 */
public record DoorSettings(boolean doors, boolean fenceGates, boolean trapdoors, boolean recursive, int radius,
                           Set<String> blacklist) {
    public static final int MIN_RADIUS = 1;
    public static final int MAX_RADIUS = 64;
    public static final DoorSettings DEFAULT = new DoorSettings(true, false, false, true, 10, Set.of());

    public DoorSettings {
        if (radius < MIN_RADIUS || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("radius out of range: " + radius);
        }
        blacklist = Set.copyOf(blacklist);
    }

    public DoorSettings withFenceGates(boolean enabled) {
        return new DoorSettings(doors, enabled, trapdoors, recursive, radius, blacklist);
    }

    public DoorSettings withTrapdoors(boolean enabled) {
        return new DoorSettings(doors, fenceGates, enabled, recursive, radius, blacklist);
    }

    public DoorSettings withRecursive(boolean enabled) {
        return new DoorSettings(doors, fenceGates, trapdoors, enabled, radius, blacklist);
    }

    public DoorSettings withBlacklist(Set<String> ids) {
        return new DoorSettings(doors, fenceGates, trapdoors, recursive, radius, ids);
    }
}
