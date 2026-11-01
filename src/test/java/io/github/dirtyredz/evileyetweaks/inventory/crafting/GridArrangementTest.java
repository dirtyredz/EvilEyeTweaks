package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.inventory.crafting.GridArrangement.Cell;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GridArrangementTest {
    private static Cell c(String kind, int count) {
        return new Cell(kind, count);
    }

    private static final Cell E = Cell.EMPTY;

    private static Map<Object, Integer> totals(List<Cell> cells) {
        Map<Object, Integer> totals = new HashMap<>();
        for (Cell cell : cells) {
            if (!cell.isEmpty()) {
                totals.merge(cell.kind(), cell.count(), Integer::sum);
            }
        }
        return totals;
    }

    @Test
    void clockwiseRotationMovesTheTopRowToTheRightColumn() {
        // 0 1 2      6 3 0
        // 3 4 5  ->  7 4 1
        // 6 7 8      8 5 2
        assertArrayEquals(new int[]{6, 3, 0, 7, 4, 1, 8, 5, 2}, GridArrangement.rotation(3, 3, true));
        assertArrayEquals(new int[]{2, 5, 8, 1, 4, 7, 0, 3, 6}, GridArrangement.rotation(3, 3, false));
        assertArrayEquals(new int[]{2, 0, 3, 1}, GridArrangement.rotation(2, 2, true));
    }

    @Test
    void fourQuarterTurnsAreTheIdentityAndCounterClockwiseUndoesClockwise() {
        List<Cell> grid = new ArrayList<>(List.of(c("a", 1), c("b", 2), E, E, c("c", 3), E, c("a", 4), E, c("d", 5)));
        List<Cell> turned = grid;
        for (int i = 0; i < 4; i++) {
            turned = GridArrangement.permute(turned, GridArrangement.rotation(3, 3, true));
        }
        assertEquals(grid, turned);
        List<Cell> back = GridArrangement.permute(GridArrangement.permute(grid, GridArrangement.rotation(3, 3, true)),
                GridArrangement.rotation(3, 3, false));
        assertEquals(grid, back);
    }

    @Test
    void nonSquareGridsDoNotRotate() {
        assertArrayEquals(new int[]{0, 1, 2, 3, 4, 5}, GridArrangement.rotation(3, 2, true));
    }

    @Test
    void balanceEvensEachKindOverItsOwnHoldersOnly() {
        List<Cell> grid = List.of(c("a", 10), c("a", 1), E, c("b", 7), E, c("a", 2), E, E, E);
        List<Cell> out = GridArrangement.balance(grid, 64);
        assertEquals(List.of(c("a", 5), c("a", 4), E, c("b", 7), E, c("a", 4), E, E, E), out);
        assertEquals(totals(grid), totals(out));
    }

    @Test
    void spreadWithOneKindUsesTheWholeGrid() {
        List<Cell> grid = List.of(c("a", 20), E, E, E, E, E, E, E, E);
        List<Cell> out = GridArrangement.spread(grid, 64);
        assertEquals(List.of(c("a", 3), c("a", 3), c("a", 2), c("a", 2), c("a", 2), c("a", 2), c("a", 2), c("a", 2), c("a", 2)), out);
        assertEquals(totals(grid), totals(out));
    }

    @Test
    void spreadGivesEmptyCellsToTheDensestKindAndNeverSplitsSingles() {
        List<Cell> grid = List.of(c("a", 8), c("b", 1), E, E);
        List<Cell> out = GridArrangement.spread(grid, 64);
        assertEquals(List.of(c("a", 3), c("b", 1), c("a", 3), c("a", 2)), out);
        assertEquals(totals(grid), totals(out));
    }

    @Test
    void anImpossibleCapLeavesTheKindUntouched() {
        List<Cell> grid = List.of(c("a", 10), c("a", 10));
        assertEquals(grid, GridArrangement.balance(grid, 4));
    }
}
