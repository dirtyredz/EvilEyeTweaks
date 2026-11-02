package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Slot;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Stack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class SortPlannerTest {
    private static final Map<String, Long> CAP = Map.of("stone", 64L, "named stone", 64L, "dirt", 64L);
    private static Slot<String> slot(int i, String key, long count) {
        return new Slot<>(i, count == 0 ? Stack.empty() : new Stack<>(key, count), true, CAP);
    }

    @Test void mergesOnlyExactKeysAndPacksInSuppliedOrder() {
        var slots = List.of(slot(9, "stone", 40), slot(10, "named stone", 1), slot(11, "stone", 40), slot(12, "dirt", 2));
        var result = SortPlanner.plan(slots, List.of(10, 9, 11, 12)).orElseThrow();
        assertEquals(List.of(new Stack<>("named stone", 1), new Stack<>("stone", 64),
                new Stack<>("stone", 16), new Stack<>("dirt", 2)), result);
        assertEquals(totals(slots.stream().map(Slot::stack).toList()), totals(result));
        assertEquals(40, slots.getFirst().stack().count());
    }

    @Test void rejectsMalformedPermutations() {
        var slots = List.of(slot(9, "stone", 1), slot(10, null, 0));
        for (var order : List.of(List.of(9), List.of(9, 9), List.of(9, 11), List.of(9, 10, 11))) {
            assertTrue(SortPlanner.plan(slots, order).isEmpty());
        }
    }

    @Test void protectedSlotsRemainUntouchedAndEmptiesTrail() {
        var protectedSlot = new Slot<>(10, new Stack<>("dirt", 9), false, CAP);
        var slots = List.of(slot(9, "stone", 3), protectedSlot, slot(11, "stone", 4));
        assertEquals(List.of(new Stack<>("stone", 7), protectedSlot.stack(), Stack.empty()),
                SortPlanner.plan(slots, List.of(11, 10, 9)).orElseThrow());
    }

    @Test void heterogeneousCapacityAndOversizedCounts() {
        var slots = List.of(new Slot<>(0, new Stack<>("stone", 4_000_000_000L), true, Map.of("stone", 3_000_000_000L)),
                new Slot<String>(1, Stack.empty(), true, Map.of("stone", 2_000_000_000L)));
        assertEquals(List.of(new Stack<>("stone", 3_000_000_000L), new Stack<>("stone", 1_000_000_000L)),
                SortPlanner.plan(slots, List.of(0, 1)).orElseThrow());
    }

    @Test void insufficientCapacityFiltersAndOverflowFailWithoutChangingInput() {
        var oversized = new Slot<>(0, new Stack<>("stone", 65), true, CAP);
        assertTrue(SortPlanner.plan(List.of(oversized), List.of(0)).isEmpty());
        assertEquals(65, oversized.stack().count());
        var filter = new Slot<String>(1, Stack.empty(), true, Map.of("dirt", 64L));
        assertTrue(SortPlanner.plan(List.of(filter, slot(2, "stone", 5)), List.of(2, 1)).isEmpty());
        var huge = new Slot<>(0, new Stack<>("stone", Long.MAX_VALUE), true, Map.of("stone", Long.MAX_VALUE));
        assertTrue(SortPlanner.plan(List.of(huge, slot(1, "stone", 1)), List.of(0, 1)).isEmpty());
    }

    @Test void rejectsAliasesAndInvalidFacts() {
        assertThrows(IllegalArgumentException.class, () -> SortPlanner.plan(List.of(slot(0, "stone", 1), slot(0, null, 0)), List.of(0, 0)));
        assertThrows(IllegalArgumentException.class, () -> new Stack<>("stone", 0));
        assertThrows(IllegalArgumentException.class, () -> new Stack<>(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new Slot<>(0, Stack.empty(), true, Map.of("stone", -1L)));
    }

    @Test void randomizedConservationAndIdempotence() {
        Random random = new Random(79841);
        for (int trial = 0; trial < 300; trial++) {
            var slots = new ArrayList<Slot<String>>();
            for (int i = 0; i < 27; i++) slots.add(slot(i, List.of("stone", "named stone", "dirt").get(random.nextInt(3)), random.nextInt(65)));
            var order = IntStream.range(0, 27).boxed().sorted(java.util.Comparator.comparing(i ->
                    slots.get(i).stack().isEmpty() ? "z" : slots.get(i).stack().key())).toList();
            var result = SortPlanner.plan(slots, order).orElseThrow();
            assertEquals(totals(slots.stream().map(Slot::stack).toList()), totals(result));
            var again = IntStream.range(0, 27).mapToObj(i -> new Slot<>(i, result.get(i), true, CAP)).toList();
            assertEquals(result, SortPlanner.plan(again, IntStream.range(0, 27).boxed().toList()).orElseThrow());
            assertTrue(result.stream().allMatch(s -> s.count() <= 64));
        }
    }

    private static Map<String, Long> totals(List<Stack<String>> stacks) {
        var totals = new HashMap<String, Long>();
        for (var stack : stacks) if (!stack.isEmpty()) totals.merge(stack.key(), stack.count(), Math::addExact);
        return totals;
    }
}
