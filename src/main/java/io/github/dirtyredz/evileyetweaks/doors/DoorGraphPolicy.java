package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Pure neighbourhood, distance and traversal rules. Iterative (no recursion depth), every position is
 * examined at most once, and the strict radius bounds the work; there is no other node cap.
 */
public final class DoorGraphPolicy {
    private DoorGraphPolicy() {
    }

    /** Euclidean distance strictly less than {@code radius}. */
    public static boolean withinRadius(BlockPos seed, BlockPos candidate, int radius) {
        return seed.distSqr(candidate) < (double) radius * radius;
    }

    /**
     * The neighbourhood of {@code center}: x and z within one block, y within {@code verticalReach},
     * excluding {@code center} itself (8 positions for reach 0, 26 for reach 1).
     */
    public static List<BlockPos> neighbours(BlockPos center, int verticalReach) {
        List<BlockPos> result = new ArrayList<>((verticalReach * 2 + 1) * 9 - 1);
        for (int dy = -verticalReach; dy <= verticalReach; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dy != 0 || dz != 0) {
                        result.add(center.offset(dx, dy, dz));
                    }
                }
            }
        }
        return result;
    }

    /**
     * Collects the seed's peers: positions reachable through members, each strictly within
     * {@code radius} of the seed. Without recursion only the seed's own neighbourhood is examined.
     * The seed itself is never returned.
     *
     * @param member answers whether a position holds a matching block; it is asked at most once per
     *               position and only for positions within the radius
     */
    public static List<BlockPos> collect(BlockPos seed, int verticalReach, int radius, boolean recursive,
                                         Predicate<BlockPos> member) {
        BlockPos origin = seed.immutable();
        List<BlockPos> peers = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        visited.add(origin);
        Deque<BlockPos> frontier = new ArrayDeque<>();
        frontier.add(origin);
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.poll();
            for (BlockPos candidate : neighbours(current, verticalReach)) {
                if (!visited.add(candidate) || !withinRadius(origin, candidate, radius) || !member.test(candidate)) {
                    continue;
                }
                peers.add(candidate);
                if (recursive) {
                    frontier.add(candidate);
                }
            }
        }
        return peers;
    }
}
