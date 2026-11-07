package io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan.Outcome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plans a complete recipe fill: which key each grid cell holds, how many batches, every withdrawal and where every
 * displaced grid item goes. Pure and all-or-nothing: either every slot's final contents are planned and conserve every
 * key exactly, or the fill is refused with an {@link Outcome}.
 *
 * <ul>
 *   <li>Supply comes from the grid first, then the player list, then the external list, each in list order.</li>
 *   <li>Each cell holds one key; a cell's current key is tried first, then keys by descending supply. A bounded
 *       backtracking search handles overlapping alternatives (one key acceptable to several cells) without letting a
 *       permissive cell consume the only candidate of a restrictive one.</li>
 *   <li>An ordinary fill targets the batches already in a matching grid plus {@code add}, capped by what is feasible;
 *       {@link RecipeFillFacts#MAX} targets the feasible maximum. A grid that does not match the recipe counts as zero
 *       batches and its items are displaced.</li>
 *   <li>External slots only ever lose items. Displaced and surplus grid items go to the player list: first onto
 *       existing stacks of the same key, then into empty slots (including slots the fill itself emptied).</li>
 *   <li>Unmovable slots (protected carriers, locked slots) are neither withdrawn from nor filled.</li>
 * </ul>
 */
public final class RecipeFillPlanner {
    private RecipeFillPlanner() {
    }

    public static <K> RecipeFillPlan<K> plan(RecipeFillFacts<K> facts) {
        for (InventoryPlan.Slot<K> slot : facts.grid()) {
            if (!slot.movable() && !slot.stack().isEmpty()) return RecipeFillPlan.refused(Outcome.BLOCKED);
        }
        Map<K, Long> supply = supply(facts);
        Search<K> search = new Search<>(facts, supply);
        long present = present(facts);
        long ceiling = search.ceiling();
        long feasible = 0;
        long low = 1;
        long high = ceiling;
        while (low <= high) {
            long mid = low + (high - low) / 2;
            if (search.assign(mid) != null) {
                feasible = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (feasible == 0) return RecipeFillPlan.refused(search.everExhausted ? Outcome.LIMIT : Outcome.MISSING);
        long target = facts.add() == RecipeFillFacts.MAX || facts.add() > feasible - present ? feasible : present + facts.add();
        List<K> assignment = search.assign(target);
        if (assignment == null) return RecipeFillPlan.refused(Outcome.LIMIT);
        return build(facts, assignment, target);
    }

    /** Batches already in the grid when it holds exactly this recipe's arrangement; zero for any other contents. */
    static <K> long present(RecipeFillFacts<K> facts) {
        long batches = Long.MAX_VALUE;
        boolean required = false;
        for (int i = 0; i < facts.cells().size(); i++) {
            InventoryPlan.Stack<K> stack = facts.grid().get(i).stack();
            Set<K> accepted = facts.cells().get(i);
            if (accepted.isEmpty()) {
                if (!stack.isEmpty()) return 0;
                continue;
            }
            if (stack.isEmpty() || !accepted.contains(stack.key())) return 0;
            required = true;
            batches = Math.min(batches, stack.count());
        }
        return required ? batches : 0;
    }

    /** Every movable unit of each key across grid, player and external slots. */
    private static <K> Map<K, Long> supply(RecipeFillFacts<K> facts) {
        Map<K, Long> supply = new LinkedHashMap<>();
        for (InventoryPlan.Slot<K> slot : facts.grid()) add(supply, slot.stack());
        for (InventoryPlan.Slot<K> slot : facts.player()) if (slot.movable()) add(supply, slot.stack());
        for (InventoryPlan.Slot<K> slot : facts.external()) if (slot.movable()) add(supply, slot.stack());
        return supply;
    }

    private static <K> void add(Map<K, Long> counts, InventoryPlan.Stack<K> stack) {
        if (!stack.isEmpty()) counts.merge(stack.key(), stack.count(), Math::addExact);
    }

    /** Bounded backtracking over cell assignments for a fixed batch count. */
    private static final class Search<K> {
        private final RecipeFillFacts<K> facts;
        private final Map<K, Long> supply;
        private final List<Integer> required = new ArrayList<>();
        private boolean exhausted;
        private boolean everExhausted;
        private int nodes;

        Search(RecipeFillFacts<K> facts, Map<K, Long> supply) {
            this.facts = facts;
            this.supply = supply;
            for (int i = 0; i < facts.cells().size(); i++) if (!facts.cells().get(i).isEmpty()) required.add(i);
        }

        /** Largest batch count any single cell could hold: no assignment can exceed it. */
        long ceiling() {
            if (required.isEmpty()) return 0;
            long ceiling = Long.MAX_VALUE;
            for (int cell : required) {
                long best = 0;
                for (K key : facts.cells().get(cell)) {
                    best = Math.max(best, Math.min(facts.grid().get(cell).capacity(key), supply.getOrDefault(key, 0L)));
                }
                ceiling = Math.min(ceiling, best);
            }
            return ceiling;
        }

        /** One key per cell (null for empty cells) holding {@code batches} each, or null when none fits. */
        List<K> assign(long batches) {
            List<List<K>> candidates = new ArrayList<>();
            for (int cell = 0; cell < facts.cells().size(); cell++) candidates.add(candidates(cell, batches));
            List<Integer> order = new ArrayList<>(required);
            order.sort(Comparator.comparingInt(cell -> candidates.get(cell).size()));
            List<K> chosen = new ArrayList<>();
            for (int i = 0; i < facts.cells().size(); i++) chosen.add(null);
            nodes = 0;
            exhausted = false;
            boolean found = place(order, 0, candidates, chosen, new HashMap<>(), batches);
            everExhausted |= exhausted;
            return found ? chosen : null;
        }

        private List<K> candidates(int cell, long batches) {
            Set<K> accepted = facts.cells().get(cell);
            List<K> keys = new ArrayList<>();
            if (!facts.grid().get(cell).movable()) return keys;
            InventoryPlan.Stack<K> current = facts.grid().get(cell).stack();
            // Supply order (first seen in grid, player, external) breaks ties deterministically.
            for (K key : supply.keySet()) {
                if (accepted.contains(key) && facts.grid().get(cell).capacity(key) >= batches && supply.get(key) >= batches) keys.add(key);
            }
            keys.sort(Comparator.<K>comparingInt(key -> !current.isEmpty() && key.equals(current.key()) ? 0 : 1)
                    .thenComparing(Comparator.<K>comparingLong(supply::get).reversed()));
            return keys;
        }

        private boolean place(List<Integer> order, int depth, List<List<K>> candidates, List<K> chosen, Map<K, Long> used, long batches) {
            if (depth == order.size()) return true;
            int cell = order.get(depth);
            for (K key : candidates.get(cell)) {
                if (++nodes > facts.budget()) {
                    exhausted = true;
                    return false;
                }
                long next = used.getOrDefault(key, 0L) + batches;
                if (next > supply.get(key)) continue;
                used.put(key, next);
                chosen.set(cell, key);
                if (place(order, depth + 1, candidates, chosen, used, batches)) return true;
                if (exhausted) return false;
                used.put(key, next - batches);
                chosen.set(cell, null);
            }
            return false;
        }
    }

    private static <K> RecipeFillPlan<K> build(RecipeFillFacts<K> facts, List<K> assignment, long batches) {
        Map<K, Long> need = new LinkedHashMap<>();
        for (K key : assignment) if (key != null) need.merge(key, batches, Math::addExact);
        // The grid's own items are reused first; whatever it holds beyond the need is displaced.
        Map<K, Long> displaced = new LinkedHashMap<>();
        for (InventoryPlan.Slot<K> slot : facts.grid()) add(displaced, slot.stack());
        Map<K, Long> missing = new LinkedHashMap<>();
        need.forEach((key, count) -> {
            long fromGrid = Math.min(count, displaced.getOrDefault(key, 0L));
            if (fromGrid > 0) displaced.merge(key, -fromGrid, Long::sum);
            if (count > fromGrid) missing.put(key, count - fromGrid);
        });
        displaced.values().removeIf(count -> count == 0);

        List<InventoryPlan.Stack<K>> player = stacks(facts.player());
        List<InventoryPlan.Stack<K>> external = stacks(facts.external());
        withdraw(facts.player(), player, missing);
        withdraw(facts.external(), external, missing);
        if (missing.values().stream().anyMatch(count -> count > 0)) return RecipeFillPlan.refused(Outcome.MISSING);
        if (!placeLeftovers(facts.player(), player, displaced)) return RecipeFillPlan.refused(Outcome.NO_SPACE);

        List<InventoryPlan.Stack<K>> grid = new ArrayList<>();
        for (K key : assignment) grid.add(key == null ? InventoryPlan.Stack.empty() : new InventoryPlan.Stack<>(key, batches));
        RecipeFillPlan<K> plan = new RecipeFillPlan<>(Outcome.FILLED, batches, grid, player, external);
        verify(facts, plan);
        return plan;
    }

    private static <K> List<InventoryPlan.Stack<K>> stacks(List<InventoryPlan.Slot<K>> slots) {
        List<InventoryPlan.Stack<K>> stacks = new ArrayList<>();
        for (InventoryPlan.Slot<K> slot : slots) stacks.add(slot.stack());
        return stacks;
    }

    private static <K> void withdraw(List<InventoryPlan.Slot<K>> slots, List<InventoryPlan.Stack<K>> after, Map<K, Long> missing) {
        for (int i = 0; i < slots.size(); i++) {
            InventoryPlan.Stack<K> stack = after.get(i);
            if (!slots.get(i).movable() || stack.isEmpty()) continue;
            long wanted = missing.getOrDefault(stack.key(), 0L);
            if (wanted == 0) continue;
            long taken = Math.min(wanted, stack.count());
            missing.put(stack.key(), wanted - taken);
            after.set(i, stack.withCount(stack.count() - taken));
        }
    }

    /** Merge onto same-key stacks first, then empty slots; false when anything is left over. */
    private static <K> boolean placeLeftovers(List<InventoryPlan.Slot<K>> slots, List<InventoryPlan.Stack<K>> after, Map<K, Long> leftovers) {
        for (Map.Entry<K, Long> entry : leftovers.entrySet()) {
            K key = entry.getKey();
            long left = entry.getValue();
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (int i = 0; i < slots.size() && left > 0; i++) {
                    InventoryPlan.Stack<K> stack = after.get(i);
                    boolean merge = pass == 0;
                    if (!slots.get(i).movable() || (merge ? stack.isEmpty() || !stack.key().equals(key) : !stack.isEmpty())) continue;
                    long room = slots.get(i).capacity(key) - stack.count();
                    if (room <= 0) continue;
                    long moved = Math.min(room, left);
                    after.set(i, new InventoryPlan.Stack<>(key, stack.count() + moved));
                    left -= moved;
                }
            }
            if (left > 0) return false;
        }
        return true;
    }

    /** Conservation by exact key, withdrawal-only externals, untouched unmovable slots and capacities. */
    private static <K> void verify(RecipeFillFacts<K> facts, RecipeFillPlan<K> plan) {
        Map<K, Long> before = new HashMap<>();
        Map<K, Long> after = new HashMap<>();
        tally(facts.grid(), plan.grid(), before, after, false);
        tally(facts.player(), plan.player(), before, after, false);
        tally(facts.external(), plan.external(), before, after, true);
        if (!before.equals(after)) throw new IllegalStateException("Recipe fill plan does not conserve items");
    }

    private static <K> void tally(List<InventoryPlan.Slot<K>> slots, List<InventoryPlan.Stack<K>> planned, Map<K, Long> before,
                                  Map<K, Long> after, boolean withdrawalOnly) {
        for (int i = 0; i < slots.size(); i++) {
            InventoryPlan.Slot<K> slot = slots.get(i);
            InventoryPlan.Stack<K> next = planned.get(i);
            add(before, slot.stack());
            add(after, next);
            if (next.equals(slot.stack())) continue;
            if (!slot.movable()) throw new IllegalStateException("Recipe fill plan changes an unmovable slot");
            boolean grew = !next.isEmpty() && (slot.stack().isEmpty() || !slot.stack().key().equals(next.key()) || next.count() > slot.stack().count());
            if (withdrawalOnly && grew) throw new IllegalStateException("Recipe fill plan inserts into carried storage");
            if (grew && next.count() > slot.capacity(next.key())) throw new IllegalStateException("Recipe fill plan exceeds a slot capacity");
        }
    }
}
