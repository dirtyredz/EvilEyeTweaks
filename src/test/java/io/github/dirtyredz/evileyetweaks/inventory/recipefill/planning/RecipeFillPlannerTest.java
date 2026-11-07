package io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan.Outcome;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeFillPlannerTest {
    private static final Map<String, Long> STACK = Map.of("plank", 64L, "stick", 64L, "oak", 64L, "birch", 64L,
            "named_plank", 64L, "pearl", 16L, "backpack", 1L, "dirt", 64L, "stone", 64L);
    private int nextIndex;

    private InventoryPlan.Slot<String> slot(String key, long count) {
        return slot(key, count, true);
    }

    private InventoryPlan.Slot<String> slot(String key, long count, boolean movable) {
        InventoryPlan.Stack<String> stack = key == null ? InventoryPlan.Stack.empty() : new InventoryPlan.Stack<>(key, count);
        return new InventoryPlan.Slot<>(nextIndex++, stack, movable, STACK);
    }

    private List<InventoryPlan.Slot<String>> empty(int n) {
        List<InventoryPlan.Slot<String>> slots = new ArrayList<>();
        for (int i = 0; i < n; i++) slots.add(slot(null, 0));
        return slots;
    }

    /** A 2x2 "crafting table" recipe: four cells that each accept the given keys. */
    private static List<Set<String>> four(Set<String> accepted) {
        return List.of(accepted, accepted, accepted, accepted);
    }

    private static Map<String, Long> totals(RecipeFillFacts<String> facts, RecipeFillPlan<String> plan) {
        Map<String, Long> counts = new HashMap<>();
        List<InventoryPlan.Stack<String>> all = new ArrayList<>();
        if (plan == null) {
            facts.grid().forEach(s -> all.add(s.stack()));
            facts.player().forEach(s -> all.add(s.stack()));
            facts.external().forEach(s -> all.add(s.stack()));
        } else {
            all.addAll(plan.grid());
            all.addAll(plan.player());
            all.addAll(plan.external());
        }
        for (var stack : all) if (!stack.isEmpty()) counts.merge(stack.key(), stack.count(), Long::sum);
        return counts;
    }

    private static long count(List<InventoryPlan.Stack<String>> stacks, String key) {
        return stacks.stream().filter(s -> !s.isEmpty() && s.key().equals(key)).mapToLong(InventoryPlan.Stack::count).sum();
    }

    @Test
    void combinesPlayerBackpackAndPouchInPriorityOrder() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(slot("plank", 1), slot(null, 0)),
                List.of(slot("plank", 2), slot("plank", 5)), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(Outcome.FILLED, plan.outcome());
        assertEquals(1, plan.batches());
        assertEquals(4, count(plan.grid(), "plank"));
        assertTrue(plan.player().get(0).isEmpty(), "player inventory is used before carried storage");
        assertTrue(plan.external().get(0).isEmpty(), "backpack before pouch");
        assertEquals(4, plan.external().get(1).count(), "pouch gives only the remainder");
        assertEquals(totals(facts, null), totals(facts, plan));
    }

    @Test
    void externalOnlyIngredientsFill() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), empty(2), List.of(slot("plank", 4)), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(Outcome.FILLED, plan.outcome());
        assertTrue(plan.external().get(0).isEmpty());
    }

    @Test
    void repeatedPlusAddsOneBatchToMatchingGrid() {
        var grid = List.of(slot("plank", 2), slot("plank", 2), slot("plank", 2), slot("plank", 2));
        var facts = RecipeFillFacts.of(four(Set.of("plank")), grid, List.of(slot("plank", 30)), List.of(), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(3, plan.batches());
        assertEquals(26, plan.player().get(0).count());
        assertEquals(totals(facts, null), totals(facts, plan));
    }

    @Test
    void maxFillsToStackLimitWithoutOverflow() {
        var facts = RecipeFillFacts.of(four(Set.of("pearl")), empty(4), List.of(slot("pearl", 16), slot("pearl", 16),
                slot("pearl", 16), slot("pearl", 16), slot("pearl", 16)), List.of(), RecipeFillFacts.MAX);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(16, plan.batches(), "capped by the 16 pearl stack size");
        assertEquals(16, plan.player().get(4).count(), "one stack is left");
    }

    @Test
    void maxIsCappedBySupply() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(slot("plank", 10)), List.of(slot("plank", 3)), RecipeFillFacts.MAX);
        assertEquals(3, RecipeFillPlanner.plan(facts).batches(), "13 planks fill three batches of four");
    }

    @Test
    void mismatchedGridIsDisplacedIntoInventory() {
        var grid = List.of(slot("dirt", 5), slot(null, 0), slot(null, 0), slot(null, 0));
        var facts = RecipeFillFacts.of(four(Set.of("plank")), grid, List.of(slot("plank", 4), slot("dirt", 60), slot(null, 0)), List.of(), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(Outcome.FILLED, plan.outcome());
        assertEquals(1, plan.batches(), "a mismatched grid counts as zero batches");
        assertEquals(64, plan.player().get(1).count(), "displaced dirt merges first");
        assertEquals("dirt", plan.player().get(0).key(), "then goes into the slot the fill emptied");
        assertEquals(1, plan.player().get(0).count());
        assertEquals(totals(facts, null), totals(facts, plan));
    }

    @Test
    void refusesWhenDisplacedItemsDoNotFit() {
        var grid = List.of(slot("dirt", 5), slot(null, 0), slot(null, 0), slot(null, 0));
        var facts = RecipeFillFacts.of(four(Set.of("plank")), grid, List.of(slot("stone", 64), slot("dirt", 64)), List.of(slot("plank", 4)), 1);
        assertEquals(Outcome.NO_SPACE, RecipeFillPlanner.plan(facts).outcome(), "withdrawal-only storage never takes leftovers");
    }

    @Test
    void refusesMissingIngredients() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(slot("plank", 3)), List.of(), 1);
        assertEquals(Outcome.MISSING, RecipeFillPlanner.plan(facts).outcome());
    }

    @Test
    void overlappingAlternativesAreReassigned() {
        // Cell 0 accepts only oak; cell 1 accepts oak or birch. Supply: one oak, one birch. A greedy pass that gives cell 1
        // the more plentiful or first-seen oak starves cell 0.
        List<Set<String>> cells = List.of(Set.of("oak"), Set.of("oak", "birch"), Set.of(), Set.of());
        var facts = RecipeFillFacts.of(cells, empty(4), List.of(slot("oak", 1), slot("birch", 1)), List.of(), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(Outcome.FILLED, plan.outcome());
        assertEquals("oak", plan.grid().get(0).key());
        assertEquals("birch", plan.grid().get(1).key());
    }

    @Test
    void componentIdentityIsExact() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(slot("named_plank", 64)), List.of(), 1);
        assertEquals(Outcome.MISSING, RecipeFillPlanner.plan(facts).outcome(), "a different component set is a different key");
    }

    @Test
    void existingVariantIsKept() {
        List<Set<String>> cells = four(Set.of("oak", "birch"));
        var grid = List.of(slot("birch", 1), slot("birch", 1), slot("birch", 1), slot("birch", 1));
        var facts = RecipeFillFacts.of(cells, grid, List.of(slot("oak", 64), slot("birch", 4)), List.of(), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(2, plan.batches());
        assertTrue(plan.grid().stream().allMatch(s -> s.key().equals("birch")), "the grid's own variant stays");
    }

    @Test
    void protectedCarrierIsNeverAnIngredientOrDestination() {
        List<Set<String>> cells = List.of(Set.of("backpack"), Set.of(), Set.of(), Set.of());
        var facts = RecipeFillFacts.of(cells, empty(4), List.of(slot("backpack", 1, false)), List.of(), 1);
        assertEquals(Outcome.MISSING, RecipeFillPlanner.plan(facts).outcome());
    }

    @Test
    void unmovableExternalSlotIsSkipped() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(), List.of(slot("plank", 64, false), slot("plank", 4)), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(64, plan.external().get(0).count(), "an inaccessible slot keeps its items");
        assertTrue(plan.external().get(1).isEmpty());
    }

    @Test
    void oversizedBackpackStackGivesOnlyWhatIsNeeded() {
        var facts = RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(), List.of(slot("plank", 4096)), RecipeFillFacts.MAX);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(64, plan.batches());
        assertEquals(4096 - 256, plan.external().get(0).count(), "the remainder stays in the stack-upgraded slot");
    }

    @Test
    void blockedGridRefuses() {
        var grid = List.of(slot("dirt", 1, false), slot(null, 0), slot(null, 0), slot(null, 0));
        var facts = RecipeFillFacts.of(four(Set.of("plank")), grid, List.of(slot("plank", 4)), List.of(), 1);
        assertEquals(Outcome.BLOCKED, RecipeFillPlanner.plan(facts).outcome());
    }

    @Test
    void exhaustedSearchRefusesExplicitly() {
        List<Set<String>> cells = List.of(Set.of("oak"), Set.of("oak", "birch"), Set.of(), Set.of());
        var facts = new RecipeFillFacts<>(cells, empty(4), List.of(slot("oak", 1), slot("birch", 1)), List.of(), 1, 1);
        assertEquals(Outcome.LIMIT, RecipeFillPlanner.plan(facts).outcome());
    }

    @Test
    void surplusGridItemsReturnToInventory() {
        // Shapeless two-cell recipe; grid holds 5 + 1 sticks. One more batch means 2 in each: the 5 shrink to 2.
        List<Set<String>> cells = List.of(Set.of("stick"), Set.of("stick"), Set.of(), Set.of());
        var grid = List.of(slot("stick", 5), slot("stick", 1), slot(null, 0), slot(null, 0));
        var facts = RecipeFillFacts.of(cells, grid, List.of(slot(null, 0)), List.of(), 1);
        var plan = RecipeFillPlanner.plan(facts);
        assertEquals(2, plan.batches());
        assertEquals(2, plan.player().get(0).count());
        assertEquals(totals(facts, null), totals(facts, plan));
    }

    @Test
    void invalidFactsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RecipeFillFacts.of(four(Set.of("plank")), empty(3), List.of(), List.of(), 1));
        assertThrows(IllegalArgumentException.class, () -> RecipeFillFacts.of(four(Set.of("plank")), empty(4), List.of(), List.of(), 0));
        var shared = slot("plank", 1);
        assertThrows(IllegalArgumentException.class, () -> RecipeFillFacts.of(List.of(Set.of("plank")), List.of(shared), List.of(shared), List.of(), 1));
    }
}
