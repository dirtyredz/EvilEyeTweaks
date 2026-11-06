package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageSelectionPolicy.Candidate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Which pouch or bag the Ender tab opens. */
class StorageSelectionPolicyTest {
    @Test
    void nothingCarriedSelectsNothing() {
        assertEquals(Optional.empty(), StorageSelectionPolicy.select(List.of()));
    }

    @Test
    void pouchBeatsWornBag() {
        Candidate pouch = new Candidate(true, false, 2);
        Candidate wornBag = new Candidate(false, true, 0);
        assertEquals(Optional.of(pouch), StorageSelectionPolicy.select(List.of(wornBag, pouch)));
    }

    @Test
    void bagIsTheFallbackWithoutPouch() {
        Candidate bag = new Candidate(false, false, 7);
        assertEquals(Optional.of(bag), StorageSelectionPolicy.select(List.of(bag)));
    }

    @Test
    void wornBeforeInventory() {
        Candidate inventory = new Candidate(true, false, 35);
        Candidate worn = new Candidate(true, true, 0);
        assertEquals(Optional.of(worn), StorageSelectionPolicy.select(List.of(inventory, worn)));
    }

    @Test
    void inventoryScansLastSlotFirst() {
        Candidate low = new Candidate(false, false, 4);
        Candidate high = new Candidate(false, false, 30);
        assertEquals(Optional.of(high), StorageSelectionPolicy.select(List.of(low, high)));
        assertEquals(Optional.of(high), StorageSelectionPolicy.select(List.of(high, low)), "order of discovery does not matter");
    }
}
