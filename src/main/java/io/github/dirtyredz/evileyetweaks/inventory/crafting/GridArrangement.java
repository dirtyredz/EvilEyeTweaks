package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure grid rearrangements. A grid is a row-major array of cells; each cell holds a kind (an opaque key
 * for "same item and components", {@code null} for empty) and a count. Every method returns a new layout
 * with exactly the same total per kind, so applying it can never create or destroy items.
 */
public final class GridArrangement {
    private GridArrangement() {
    }

    /** One grid cell: {@code kind == null} means empty (count 0). */
    public record Cell(Object kind, int count) {
        public static final Cell EMPTY = new Cell(null, 0);

        public boolean isEmpty() {
            return kind == null || count <= 0;
        }
    }

    /**
     * Source index for every target index when rotating a {@code width x height} grid a quarter turn. Only
     * square grids rotate; other shapes return the identity.
     */
    public static int[] rotation(int width, int height, boolean clockwise) {
        int[] from = new int[width * height];
        for (int i = 0; i < from.length; i++) {
            from[i] = i;
        }
        if (width != height) {
            return from;
        }
        int n = width;
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                int target = row * n + col;
                // Clockwise: the cell landing at (row, col) came from (n - 1 - col, row).
                from[target] = clockwise ? (n - 1 - col) * n + row : col * n + (n - 1 - row);
            }
        }
        return from;
    }

    /** Applies a source-index permutation from {@link #rotation}. */
    public static List<Cell> permute(List<Cell> cells, int[] from) {
        List<Cell> out = new ArrayList<>(cells.size());
        for (int i = 0; i < cells.size(); i++) {
            out.add(cells.get(from[i]));
        }
        return out;
    }

    /**
     * Evens out each kind across the cells that already hold it: every holder gets {@code total / n}, the
     * first {@code total % n} holders (grid order) one more. No holder may exceed {@code maxPerCell}.
     */
    public static List<Cell> balance(List<Cell> cells, int maxPerCell) {
        Map<Object, List<Integer>> holders = holders(cells);
        List<Cell> out = new ArrayList<>(cells);
        for (Map.Entry<Object, List<Integer>> entry : holders.entrySet()) {
            distribute(out, entry.getKey(), entry.getValue(), total(cells, entry.getKey()), maxPerCell);
        }
        return out;
    }

    /**
     * Like {@link #balance} but also fills empty cells: each empty cell (grid order) joins the kind whose
     * items are currently most concentrated per holder, provided that kind has more items than holders.
     * With a single kind, that kind spreads over the whole grid.
     */
    public static List<Cell> spread(List<Cell> cells, int maxPerCell) {
        Map<Object, List<Integer>> holders = holders(cells);
        Map<Object, Integer> totals = new LinkedHashMap<>();
        for (Object kind : holders.keySet()) {
            totals.put(kind, total(cells, kind));
        }
        for (int i = 0; i < cells.size(); i++) {
            if (!cells.get(i).isEmpty()) {
                continue;
            }
            Object best = null;
            double bestDensity = 1.0;
            for (Map.Entry<Object, List<Integer>> entry : holders.entrySet()) {
                double density = (double) totals.get(entry.getKey()) / entry.getValue().size();
                if (density > bestDensity) {
                    best = entry.getKey();
                    bestDensity = density;
                }
            }
            if (best != null) {
                holders.get(best).add(i);
            }
        }
        List<Cell> out = new ArrayList<>(cells);
        for (Map.Entry<Object, List<Integer>> entry : holders.entrySet()) {
            List<Integer> slots = new ArrayList<>(entry.getValue());
            slots.sort(Integer::compare);
            distribute(out, entry.getKey(), slots, totals.get(entry.getKey()), maxPerCell);
        }
        return out;
    }

    private static Map<Object, List<Integer>> holders(List<Cell> cells) {
        Map<Object, List<Integer>> holders = new LinkedHashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            if (!cell.isEmpty()) {
                holders.computeIfAbsent(cell.kind(), k -> new ArrayList<>()).add(i);
            }
        }
        return holders;
    }

    private static int total(List<Cell> cells, Object kind) {
        int total = 0;
        for (Cell cell : cells) {
            if (!cell.isEmpty() && cell.kind().equals(kind)) {
                total += cell.count();
            }
        }
        return total;
    }

    /** Writes {@code total} items of {@code kind} over {@code slots}; overflow beyond the caps stays in the first slots' order. */
    private static void distribute(List<Cell> out, Object kind, List<Integer> slots, int total, int maxPerCell) {
        int n = slots.size();
        int base = total / n;
        int extra = total % n;
        int[] counts = new int[n];
        int overflow = 0;
        for (int j = 0; j < n; j++) {
            int want = base + (j < extra ? 1 : 0);
            counts[j] = Math.min(want, maxPerCell);
            overflow += want - counts[j];
        }
        for (int j = 0; j < n && overflow > 0; j++) {
            int room = maxPerCell - counts[j];
            int add = Math.min(room, overflow);
            counts[j] += add;
            overflow -= add;
        }
        if (overflow > 0) {
            // Caps too small to hold everything: leave this kind exactly as it was.
            return;
        }
        for (int j = 0; j < n; j++) {
            out.set(slots.get(j), counts[j] == 0 ? Cell.EMPTY : new Cell(kind, counts[j]));
        }
    }
}
