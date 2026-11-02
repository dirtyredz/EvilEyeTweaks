package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Slot;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Stack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/** Merge exact keys and pack a server-validated source permutation. No writes or partial results. */
public final class SortPlanner {
    private SortPlanner() { }

    public static <K> Optional<List<Stack<K>>> plan(List<Slot<K>> slots, List<Integer> sourceOrder) {
        InventoryPlan.validateDistinct(slots);
        var byIndex = new HashMap<Integer, Slot<K>>();
        slots.forEach(slot -> byIndex.put(slot.index(), slot));
        if (sourceOrder.size() != slots.size() || new HashSet<>(sourceOrder).size() != slots.size()
                || !byIndex.keySet().equals(new HashSet<>(sourceOrder))) {
            return Optional.empty();
        }
        var totals = new LinkedHashMap<K, Long>();
        try {
            for (int index : sourceOrder) {
                Slot<K> slot = byIndex.get(index);
                if (slot.movable() && !slot.stack().isEmpty()) {
                    totals.merge(slot.stack().key(), slot.stack().count(), Math::addExact);
                }
            }
        } catch (ArithmeticException overflow) {
            return Optional.empty();
        }
        var result = new ArrayList<Stack<K>>(slots.size());
        for (Slot<K> slot : slots) result.add(slot.movable() ? Stack.empty() : slot.stack());
        int destination = 0;
        for (var entry : totals.entrySet()) {
            long remaining = entry.getValue();
            while (remaining > 0 && destination < slots.size()) {
                Slot<K> slot = slots.get(destination);
                if (!slot.movable()) { destination++; continue; }
                // Restricted slots are not silently skipped: doing so could strand a later key.
                // Reject the complete plan and leave the original store untouched instead.
                long capacity = slot.capacity(entry.getKey());
                if (capacity == 0) return Optional.empty();
                long moved = Math.min(remaining, capacity);
                result.set(destination++, new Stack<>(entry.getKey(), moved));
                remaining -= moved;
            }
            if (remaining != 0) return Optional.empty();
        }
        return Optional.of(List.copyOf(result));
    }
}
