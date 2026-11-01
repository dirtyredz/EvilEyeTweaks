package io.github.dirtyredz.evileyetweaks.world.trees;

import io.github.dirtyredz.evileyetweaks.config.TreeSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Finds the tree a broken log belongs to (FallingTree's whole-tree detection). Pure: block facts come
 * from a lookup, so the walk is tested without a world. One breadth-first walk over the 26 neighbours,
 * with each position classified at most once:
 * <ul>
 *   <li>logs join only from logs (the broken log included);</li>
 *   <li>wart blocks join from any tree block within 4 blocks horizontally of the broken log;</li>
 *   <li>mangrove roots join from any tree block;</li>
 *   <li>leaves never join, so they are not walked; they only decide whether the logs are a tree.</li>
 * </ul>
 * The walk stops as soon as the tree has more blocks than the scan limit.
 */
public final class TreeScan {
    private static final int WART_REACH = 4;

    private TreeScan() {
    }

    /** One block of the tree with its walk distance (in steps) from the broken log. */
    public record Found(BlockPos pos, TreePart part, int depth) {
    }

    public enum Status {
        /** A tree; {@link Result#parts()} lists the blocks to fell (the broken log excluded). */
        TREE,
        /** More blocks than the scan limit: no felling. */
        TOO_BIG_TO_SCAN,
        /** Not a tree (no leaves around the top log, or only the broken log): no felling. */
        NOT_A_TREE
    }

    /**
     * @param parts blocks to fell, furthest first; empty unless {@link Status#TREE}
     */
    public record Result(Status status, List<Found> parts) {
        static Result of(Status status) {
            return new Result(status, List.of());
        }
    }

    /**
     * @param origin   the log being broken (already known to be a log)
     * @param classify block facts for a position, relative to the broken log's kind
     */
    public static Result scan(BlockPos origin, Function<BlockPos, TreePart> classify, TreeSettings settings) {
        Map<BlockPos, TreePart> seen = new HashMap<>();
        Map<BlockPos, Found> tree = new HashMap<>();
        ArrayDeque<Found> queue = new ArrayDeque<>();
        Found start = new Found(origin.immutable(), TreePart.LOG, 0);
        tree.put(start.pos(), start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Found parent = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos pos = parent.pos().offset(dx, dy, dz);
                        if (tree.containsKey(pos)) {
                            continue;
                        }
                        TreePart part = seen.computeIfAbsent(pos, classify);
                        if (joins(parent.part(), part, pos, origin, settings)) {
                            Found found = new Found(pos, part, parent.depth() + 1);
                            tree.put(pos, found);
                            if (tree.size() > settings.maxScanSize()) {
                                return Result.of(Status.TOO_BIG_TO_SCAN);
                            }
                            queue.add(found);
                        }
                    }
                }
            }
        }
        tree.remove(start.pos());
        Found top = topLog(tree.values());
        if (top != null) {
            int limit = top.pos().getY() + 1;
            tree.values().removeIf(f -> f.part() == TreePart.WART && f.pos().getY() > limit);
        }
        if (settings.minimumLeavesAround() > 0
                && (top == null || leavesAround(top.pos(), classify, seen, settings) < settings.minimumLeavesAround())) {
            return Result.of(Status.NOT_A_TREE);
        }
        if (tree.isEmpty()) {
            return Result.of(Status.NOT_A_TREE);
        }
        List<Found> parts = new ArrayList<>(tree.values());
        Comparator<Found> furthestFirst = Comparator.comparingInt(Found::depth);
        Comparator<Found> highestFirst = Comparator.comparingInt(f -> f.pos().getY());
        parts.sort(furthestFirst.reversed().thenComparing(highestFirst.reversed())
                .thenComparing(Found::pos, BlockPos::compareTo));
        return new Result(Status.TREE, List.copyOf(parts));
    }

    private static boolean joins(TreePart parent, TreePart part, BlockPos pos, BlockPos origin, TreeSettings settings) {
        return switch (part) {
            case LOG -> parent == TreePart.LOG;
            case WART -> settings.breakNetherWarts()
                    && Math.abs(pos.getX() - origin.getX()) <= WART_REACH && Math.abs(pos.getZ() - origin.getZ()) <= WART_REACH;
            case ROOTS -> settings.breakMangroveRoots();
            default -> false;
        };
    }

    /** The highest log to fell (the broken log does not count); ties go to the nearest, then position order. */
    private static Found topLog(Iterable<Found> parts) {
        Found top = null;
        for (Found f : parts) {
            if (f.part() != TreePart.LOG) {
                continue;
            }
            if (top == null || f.pos().getY() > top.pos().getY()
                    || (f.pos().getY() == top.pos().getY() && (f.depth() < top.depth()
                    || (f.depth() == top.depth() && f.pos().compareTo(top.pos()) < 0)))) {
                top = f;
            }
        }
        return top;
    }

    private static int leavesAround(BlockPos log, Function<BlockPos, TreePart> classify, Map<BlockPos, TreePart> seen,
                                    TreeSettings settings) {
        int count = 0;
        for (Direction side : Direction.values()) {
            TreePart part = seen.computeIfAbsent(log.relative(side), classify);
            if (part == TreePart.LEAF || part == TreePart.WART
                    || (part == TreePart.PERSISTENT_LEAF && settings.includePersistentLeaves())) {
                count++;
            }
        }
        return count;
    }
}
