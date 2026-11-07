package io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;

import java.util.List;

/**
 * The complete result of one recipe fill: every grid, player and external slot after the fill, parallel to the
 * {@link RecipeFillFacts} lists, or a refusal with no slot lists at all. A plan is never partial.
 */
public record RecipeFillPlan<K>(Outcome outcome, long batches, List<InventoryPlan.Stack<K>> grid,
                                List<InventoryPlan.Stack<K>> player, List<InventoryPlan.Stack<K>> external) {
    /** Why a fill did or did not happen. Names are wire and IMC values; never rename one. */
    public enum Outcome {
        /** The grid now holds {@link #batches()} batches. */
        FILLED,
        /** Not even one batch can be assembled from the grid, inventory and carried storage. */
        MISSING,
        /** The displaced grid items do not fit back into the player inventory. */
        NO_SPACE,
        /** The bounded assignment search ran out before finding an arrangement. */
        LIMIT,
        /** A grid slot refuses to give up its item. */
        BLOCKED
    }

    public RecipeFillPlan {
        grid = grid == null ? null : List.copyOf(grid);
        player = player == null ? null : List.copyOf(player);
        external = external == null ? null : List.copyOf(external);
        if ((outcome == Outcome.FILLED) != (grid != null)) throw new IllegalArgumentException("Only a fill carries slots");
    }

    static <K> RecipeFillPlan<K> refused(Outcome outcome) {
        return new RecipeFillPlan<>(outcome, 0, null, null, null);
    }

    public boolean filled() {
        return outcome == Outcome.FILLED;
    }
}
