package io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Immutable input of one recipe fill. Pure: keys are copied item/component identities, never live stacks.
 *
 * @param cells    per grid cell, row-major: the keys its ingredient accepts; an empty set means the cell must end empty
 * @param grid     the grid's current contents and per-key capacity, parallel to {@code cells}
 * @param player   the player's main inventory and hotbar in withdrawal priority order; also where displaced grid items go
 * @param external carried storage slots in withdrawal priority order (backpack before Pouch); withdrawal only
 * @param add      batches to add to an already matching grid ({@link #MAX} fills as many as possible)
 * @param budget   most assignment nodes one feasibility search may visit before the fill is refused
 */
public record RecipeFillFacts<K>(List<Set<K>> cells, List<InventoryPlan.Slot<K>> grid, List<InventoryPlan.Slot<K>> player,
                                 List<InventoryPlan.Slot<K>> external, long add, int budget) {
    /** Fill as many batches as fit; never added to the existing batch count, so it cannot overflow. */
    public static final long MAX = Long.MAX_VALUE;
    /** Default search bound: far above any 3x3 crafting assignment, small enough to stay in one tick. */
    public static final int DEFAULT_BUDGET = 20_000;

    public RecipeFillFacts {
        cells = cells.stream().map(Set::copyOf).toList();
        grid = List.copyOf(grid);
        player = List.copyOf(player);
        external = List.copyOf(external);
        if (cells.size() != grid.size()) throw new IllegalArgumentException("One grid slot per cell");
        if (add < 1) throw new IllegalArgumentException("A fill adds at least one batch");
        if (budget < 1) throw new IllegalArgumentException("Search budget must be positive");
        List<InventoryPlan.Slot<K>> all = new ArrayList<>(grid);
        all.addAll(player);
        all.addAll(external);
        InventoryPlan.validateDistinct(all);
    }

    public static <K> RecipeFillFacts<K> of(List<Set<K>> cells, List<InventoryPlan.Slot<K>> grid, List<InventoryPlan.Slot<K>> player,
                                            List<InventoryPlan.Slot<K>> external, long add) {
        return new RecipeFillFacts<>(cells, grid, player, external, add, DEFAULT_BUDGET);
    }
}
