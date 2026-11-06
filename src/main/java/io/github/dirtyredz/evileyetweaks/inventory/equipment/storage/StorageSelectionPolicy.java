package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Which ender item the Ender tab opens when the player carries several, deterministically: a Pouch before a Bag (the
 * pouch is the player's own ender chest); a worn item before one in the inventory; within the inventory the last slot
 * first, the order the native open key scans in.
 */
public final class StorageSelectionPolicy {
    /**
     * @param pouch true for an Ender Pouch, false for an Ender Bag
     * @param worn  true when found in a functional curio slot
     * @param index the inventory slot, or the curio scan order when worn
     */
    public record Candidate(boolean pouch, boolean worn, int index) {
    }

    private static final Comparator<Candidate> ORDER = Comparator.comparing((Candidate c) -> !c.pouch())
            .thenComparing(c -> !c.worn())
            .thenComparing(c -> c.worn() ? c.index() : -c.index());

    private StorageSelectionPolicy() {
    }

    public static Optional<Candidate> select(List<Candidate> candidates) {
        return candidates.stream().min(ORDER);
    }
}
