package io.github.dirtyredz.evileyetweaks.inventory.actions;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable planning facts, never live stacks. K must include item identity and every component. */
public final class InventoryPlan {
    private InventoryPlan() { }

    public record Stack<K>(K key, long count) {
        public Stack {
            if (count < 0 || (key == null) != (count == 0)) {
                throw new IllegalArgumentException("Empty stacks must have null key and zero count");
            }
        }

        public static <K> Stack<K> empty() { return new Stack<>(null, 0); }
        public boolean isEmpty() { return count == 0; }
        public Stack<K> withCount(long count) { return count == 0 ? empty() : new Stack<>(key, count); }
    }

    /** Capacity is already intersected with per-item, per-slot and adapter limits; absence rejects. */
    public record Slot<K>(int index, Stack<K> stack, boolean movable, Map<K, Long> capacities) {
        public Slot {
            if (index < 0) throw new IllegalArgumentException("Negative slot index");
            Objects.requireNonNull(stack);
            capacities = Map.copyOf(capacities);
            if (capacities.values().stream().anyMatch(n -> n < 0)) {
                throw new IllegalArgumentException("Negative capacity");
            }
        }

        public long capacity(K key) { return capacities.getOrDefault(key, 0L); }
    }

    /** Index lists are authoritative adapter groups, in logical row-major order. Aliases are forbidden. */
    public static void validateDistinct(List<? extends Slot<?>> slots) {
        var indices = new HashSet<Integer>();
        for (Slot<?> slot : slots) {
            if (!indices.add(slot.index())) throw new IllegalArgumentException("Duplicate storage slot");
        }
    }
}
