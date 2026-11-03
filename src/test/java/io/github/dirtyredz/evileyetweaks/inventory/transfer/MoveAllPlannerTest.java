package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Slot;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Stack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MoveAllPlannerTest {
    private static Slot<String> slot(int i, String key, long count, boolean movable, long capacity) {
        return new Slot<>(i, count == 0 ? Stack.empty() : new Stack<>(key, count), movable, Map.of("a", capacity, "b", capacity));
    }

    @Test void matchingUsesOriginalDestinationKeysInBothDirections() {
        for (boolean reverse : new boolean[]{false, true}) {
            int source = reverse ? 0 : 9, target = reverse ? 9 : 0;
            var result = MoveAllPlanner.plan(List.of(slot(source, "a", 12, true, 64), slot(source + 1, "b", 7, true, 64)),
                    List.of(slot(target, null, 0, true, 64), slot(target + 1, "a", 60, true, 64), slot(target + 2, null, 0, true, 64)), TransferMode.MATCHING);
            assertEquals(List.of(Stack.empty(), new Stack<>("b", 7)), result.sources());
            assertEquals(List.of(new Stack<>("a", 8), new Stack<>("a", 64), Stack.empty()), result.destinations());
        }
    }

    @Test void matchingEmptyAndFullDestinationsLeaveSources() {
        var source = List.of(slot(9, "a", 12, true, 64));
        for (var target : List.of(slot(0, null, 0, true, 64), slot(0, "a", 64, true, 64))) {
            assertEquals(List.of(new Stack<>("a", 12)), MoveAllPlanner.plan(source, List.of(target), TransferMode.MATCHING).sources());
        }
        var result = MoveAllPlanner.plan(source, List.of(slot(0, "a", 60, true, 64)), TransferMode.MATCHING);
        assertEquals(8, result.sources().getFirst().count());
        assertEquals(64, result.destinations().getFirst().count());
    }

    @Test void matchingDistinguishesComponentsOfSameItem() {
        record Key(String item, String components) { }
        var plain = new Key("stone", "");
        var named = new Key("stone", "custom_name=Separate");
        var capacity = Map.of(plain, 64L, named, 64L);
        var source = List.of(new Slot<>(9, new Stack<>(named, 5), true, capacity));
        var target = List.of(new Slot<>(0, new Stack<>(plain, 1), true, capacity), new Slot<Key>(1, Stack.empty(), true, capacity));
        assertEquals(List.of(new Stack<>(named, 5)), MoveAllPlanner.plan(source, target, TransferMode.MATCHING).sources());
    }

    @Test void mergesBeforeEmptySlotsAndLeavesRemaindersAtSource() {
        var source = List.of(slot(9, "a", 80, true, 64));
        var destination = List.of(slot(0, null, 0, true, 16), slot(1, "a", 60, true, 64));
        var result = MoveAllPlanner.plan(source, destination);
        assertEquals(List.of(new Stack<>("a", 60)), result.sources());
        assertEquals(List.of(new Stack<>("a", 16), new Stack<>("a", 64)), result.destinations());
        assertEquals(80, source.getFirst().stack().count());
    }

    @Test void protectsSourcesAndDestinationsAndHonorsFilters() {
        var source = List.of(slot(9, "a", 5, false, 64), slot(10, "b", 6, true, 64));
        var destination = List.of(new Slot<String>(0, Stack.empty(), true, Map.of("a", 64L)), slot(1, null, 0, false, 64));
        var result = MoveAllPlanner.plan(source, destination);
        assertEquals(source.stream().map(Slot::stack).toList(), result.sources());
        assertEquals(destination.stream().map(Slot::stack).toList(), result.destinations());
    }

    @Test void oversizedCountsAndNearLongLimitDoNotOverflow() {
        var result = MoveAllPlanner.plan(List.of(slot(9, "a", Long.MAX_VALUE, true, Long.MAX_VALUE)),
                List.of(slot(0, "a", Long.MAX_VALUE - 4, true, Long.MAX_VALUE)));
        assertEquals(Long.MAX_VALUE - 4, result.sources().getFirst().count());
        assertEquals(Long.MAX_VALUE, result.destinations().getFirst().count());
    }

    @Test void aliasesAcrossGroupsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> MoveAllPlanner.plan(List.of(slot(0, "a", 2, true, 64)),
                List.of(slot(0, null, 0, true, 64))));
    }

    @Test void randomizedBothDirectionsConserveEveryKeyAndProtectSlots() {
        Random random = new Random(62721);
        for (int trial = 0; trial < 300; trial++) {
            var left = new ArrayList<Slot<String>>();
            var right = new ArrayList<Slot<String>>();
            for (int i = 0; i < 54; i++) {
                var slot = slot(i, random.nextBoolean() ? "a" : "b", random.nextInt(100000), random.nextBoolean(), 100000);
                (i < 27 ? left : right).add(slot);
            }
            for (var mode : TransferMode.values()) {
                verify(left, right, mode);
                verify(right, left, mode);
            }
        }
    }

    private static void verify(List<Slot<String>> sources, List<Slot<String>> destinations, TransferMode mode) {
        var before = new HashMap<String, Long>();
        sources.forEach(s -> add(before, s.stack()));
        destinations.forEach(s -> add(before, s.stack()));
        var result = MoveAllPlanner.plan(sources, destinations, mode);
        var after = new HashMap<String, Long>();
        result.sources().forEach(s -> add(after, s));
        result.destinations().forEach(s -> add(after, s));
        assertEquals(before, after);
        for (int i = 0; i < sources.size(); i++) {
            if (!sources.get(i).movable()) assertEquals(sources.get(i).stack(), result.sources().get(i));
        }
        for (int i = 0; i < destinations.size(); i++) {
            if (!destinations.get(i).movable()) assertEquals(destinations.get(i).stack(), result.destinations().get(i));
        }
    }

    private static void add(Map<String, Long> totals, Stack<String> stack) {
        if (!stack.isEmpty()) totals.merge(stack.key(), stack.count(), Math::addExact);
    }
}
