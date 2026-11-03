package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Slot;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan.Stack;

import java.util.ArrayList;
import java.util.List;

/** Direction is expressed by the adapter's source/destination groups; leftovers stay in their source. */
public final class MoveAllPlanner {
    private MoveAllPlanner() { }

    public record Result<K>(List<Stack<K>> sources, List<Stack<K>> destinations) {
        public Result { sources = List.copyOf(sources); destinations = List.copyOf(destinations); }
    }

    public static <K> Result<K> plan(List<Slot<K>> sources, List<Slot<K>> destinations) {
        return plan(sources, destinations, TransferMode.ALL);
    }

    public static <K> Result<K> plan(List<Slot<K>> sources, List<Slot<K>> destinations, TransferMode mode) {
        java.util.Objects.requireNonNull(mode);
        var all = new ArrayList<>(sources);
        all.addAll(destinations);
        InventoryPlan.validateDistinct(all);
        var from = new ArrayList<>(sources.stream().map(Slot::stack).toList());
        var to = new ArrayList<>(destinations.stream().map(Slot::stack).toList());
        // Membership is frozen before any transfer; incoming stacks cannot authorize later types.
        var present = new java.util.HashSet<K>();
        for (var slot : destinations) if (!slot.stack().isEmpty()) present.add(slot.stack().key());
        for (int s = 0; s < sources.size(); s++) {
            Stack<K> source = from.get(s);
            if (!sources.get(s).movable() || source.isEmpty()
                    || mode == TransferMode.MATCHING && !present.contains(source.key())) continue;
            long remaining = source.count();
            // Existing compatible stacks first, even when an earlier empty slot has room.
            for (int pass = 0; pass < 2; pass++) {
                for (int d = 0; d < destinations.size() && remaining > 0; d++) {
                    Slot<K> slot = destinations.get(d);
                    Stack<K> target = to.get(d);
                    if (!slot.movable() || target.isEmpty() != (pass == 1)
                            || (!target.isEmpty() && !target.key().equals(source.key()))) continue;
                    long capacity = slot.capacity(source.key());
                    long room = capacity > target.count() ? capacity - target.count() : 0;
                    long moved = Math.min(remaining, room);
                    if (moved == 0) continue;
                    to.set(d, new Stack<>(source.key(), Math.addExact(target.count(), moved)));
                    remaining -= moved;
                }
            }
            from.set(s, source.withCount(remaining));
        }
        return new Result<>(from, to);
    }
}
