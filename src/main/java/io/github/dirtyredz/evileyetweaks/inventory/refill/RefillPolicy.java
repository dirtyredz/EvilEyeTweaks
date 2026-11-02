package io.github.dirtyredz.evileyetweaks.inventory.refill;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Pure candidate selection. Provenance and lifecycle must be validated again by the server before a write. */
public final class RefillPolicy {
    public static final int RESERVE = 10;

    private RefillPolicy() { }

    public enum Cause { USE, BREAK, DROP, TRANSFER, CRAFT }
    public enum Hand { SELECTED, OFFHAND, NONE }

    public record Context(Cause cause, Hand hand, boolean optedIn, boolean suspended,
                          boolean alive, boolean sameSession, boolean emptyResult, boolean loyalty) {
        public boolean permitsConsumption() {
            return (cause == Cause.USE || cause == Cause.BREAK) && hand != Hand.NONE
                    && optedIn && !suspended && alive && sameSession && emptyResult && !loyalty;
        }
    }

    /** exactKey includes damage; toolKey includes item and every component except damage. */
    public record Candidate<K>(int inventoryIndex, K exactKey, K toolKey, Set<String> kinds,
                               int tier, long remainingDurability, long count, boolean loyalty) {
        public Candidate {
            if (inventoryIndex < 0 || remainingDurability < 0 || count <= 0) {
                throw new IllegalArgumentException("Invalid candidate facts");
            }
            java.util.Objects.requireNonNull(exactKey);
            java.util.Objects.requireNonNull(toolKey);
            kinds = Set.copyOf(kinds);
        }
        public boolean mainStorage() { return inventoryIndex >= 9 && inventoryIndex < 36; }
    }

    public static <K> int consumed(Context context, K usedKey, List<Candidate<K>> candidates) {
        if (!context.permitsConsumption()) return -1;
        return candidates.stream().filter(Candidate::mainStorage)
                .filter(c -> !c.loyalty() && c.exactKey().equals(usedKey))
                .sorted(Comparator.<Candidate<K>>comparingLong(Candidate::count).reversed()
                        .thenComparingInt(Candidate::inventoryIndex))
                .mapToInt(Candidate::inventoryIndex).findFirst().orElse(-1);
    }

    /** Identical item/components except damage always win; same-kind fallback ranks tier before durability. */
    public static <K> int tool(Candidate<K> held, List<Candidate<K>> candidates) {
        if (held.loyalty() || held.remainingDurability() == 0 || held.remainingDurability() > RESERVE) return -1;
        return candidates.stream().filter(Candidate::mainStorage)
                .filter(c -> !c.loyalty() && c.remainingDurability() > RESERVE && c.count() == 1)
                .filter(c -> c.toolKey().equals(held.toolKey()) || c.kinds().stream().anyMatch(held.kinds()::contains))
                .sorted(Comparator.<Candidate<K>, Boolean>comparing(c -> !c.toolKey().equals(held.toolKey()))
                        .thenComparing(Comparator.<Candidate<K>>comparingInt(Candidate::tier).reversed())
                        .thenComparing(Comparator.<Candidate<K>>comparingLong(Candidate::remainingDurability).reversed())
                        .thenComparingInt(Candidate::inventoryIndex))
                .mapToInt(Candidate::inventoryIndex).findFirst().orElse(-1);
    }
}
