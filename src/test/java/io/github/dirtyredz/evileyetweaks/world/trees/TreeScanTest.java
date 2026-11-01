package io.github.dirtyredz.evileyetweaks.world.trees;

import io.github.dirtyredz.evileyetweaks.config.TreeSettings;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Whole-tree detection on synthetic block maps: membership, limits, the leaf check and order. */
class TreeScanTest {
    private static final BlockPos BASE = new BlockPos(0, 64, 0);
    private static final TreeSettings SETTINGS = TreeSettings.DEFAULT;

    private final Map<BlockPos, TreePart> world = new HashMap<>();

    private TreeScan.Result scan(TreeSettings settings) {
        return TreeScan.scan(BASE, pos -> world.getOrDefault(pos, TreePart.OTHER), settings);
    }

    /** A straight trunk of {@code height} logs from BASE with one leaf on each side of the top log. */
    private void trunk(int height) {
        for (int y = 0; y < height; y++) {
            world.put(BASE.above(y), TreePart.LOG);
        }
        BlockPos top = BASE.above(height - 1);
        world.put(top.north(), TreePart.LEAF);
        world.put(top.south(), TreePart.LEAF);
        world.put(top.above(), TreePart.LEAF);
    }

    @Test
    void trunkIsFelledFurthestFirstWithoutTheBrokenLog() {
        trunk(5);
        TreeScan.Result result = scan(SETTINGS);
        assertEquals(TreeScan.Status.TREE, result.status());
        List<TreeScan.Found> parts = result.parts();
        assertEquals(4, parts.size());
        assertFalse(parts.stream().anyMatch(f -> f.pos().equals(BASE)));
        assertEquals(BASE.above(4), parts.get(0).pos());
        assertEquals(BASE.above(1), parts.get(3).pos());
    }

    @Test
    void diagonalLogsJoinButOtherKindsAndLeavesDoNot() {
        trunk(3);
        world.put(BASE.above(1).offset(1, 1, 1), TreePart.LOG);
        world.put(BASE.offset(1, 0, 0), TreePart.OTHER);
        TreeScan.Result result = scan(SETTINGS);
        assertEquals(3, result.parts().size());
        assertTrue(result.parts().stream().allMatch(f -> f.part() == TreePart.LOG));
    }

    @Test
    void logsAreNotReachedThroughLeaves() {
        trunk(3);
        world.put(BASE.above(3).north(), TreePart.LEAF);
        world.put(BASE.above(4).north(2), TreePart.LOG);
        assertEquals(2, scan(SETTINGS).parts().size());
    }

    @Test
    void noLeavesBesideTheTopLogIsNotATree() {
        for (int y = 0; y < 4; y++) {
            world.put(BASE.above(y), TreePart.LOG);
        }
        assertEquals(TreeScan.Status.NOT_A_TREE, scan(SETTINGS).status());
        world.put(BASE.above(3).east(), TreePart.PERSISTENT_LEAF);
        assertEquals(TreeScan.Status.TREE, scan(SETTINGS).status());
        TreeSettings noPersistent = new TreeSettings(true, 500, 100, true, false, true, true, 1, false, true, false);
        assertEquals(TreeScan.Status.NOT_A_TREE, scan(noPersistent).status());
    }

    @Test
    void aSingleLogIsNotATree() {
        world.put(BASE, TreePart.LOG);
        world.put(BASE.north(), TreePart.LEAF);
        assertEquals(TreeScan.Status.NOT_A_TREE, scan(SETTINGS).status());
    }

    @Test
    void scanStopsAboveTheScanLimit() {
        trunk(30);
        TreeSettings small = new TreeSettings(true, 20, 100, true, false, true, true, 1, true, true, false);
        assertEquals(TreeScan.Status.TOO_BIG_TO_SCAN, scan(small).status());
        TreeSettings exact = new TreeSettings(true, 30, 100, true, false, true, true, 1, true, true, false);
        assertEquals(TreeScan.Status.TREE, scan(exact).status());
    }

    @Test
    void wartsJoinWithinFourBlocksAndNotFarAboveTheTopLog() {
        trunk(4);
        world.put(BASE.above(3).east(), TreePart.WART);
        world.put(BASE.above(3).east(2), TreePart.WART);
        world.put(BASE.above(3).east(3), TreePart.WART);
        world.put(BASE.above(3).east(4), TreePart.WART);
        world.put(BASE.above(3).east(5), TreePart.WART);
        world.put(BASE.above(4).east(), TreePart.WART);
        world.put(BASE.above(5).east(), TreePart.WART);
        TreeScan.Result result = scan(SETTINGS);
        long warts = result.parts().stream().filter(f -> f.part() == TreePart.WART).count();
        // east 1..4 at the top log's height plus one block above it; east 5 is too far, y+2 too high
        assertEquals(5, warts);
        TreeSettings noWarts = new TreeSettings(true, 500, 100, true, false, false, true, 1, true, true, false);
        assertTrue(scan(noWarts).parts().stream().noneMatch(f -> f.part() == TreePart.WART));
    }

    @Test
    void mangroveRootsJoinFromAnyTreeBlock() {
        trunk(3);
        world.put(BASE.below(), TreePart.ROOTS);
        world.put(BASE.below(2).west(), TreePart.ROOTS);
        assertEquals(4, scan(SETTINGS).parts().size());
        TreeSettings noRoots = new TreeSettings(true, 500, 100, true, false, true, false, 1, true, true, false);
        assertEquals(2, scan(noRoots).parts().size());
    }
}
