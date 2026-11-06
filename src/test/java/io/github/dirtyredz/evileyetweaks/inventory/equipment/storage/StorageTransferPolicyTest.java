package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageTransferPolicy.Range;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shift-click routing, source protection and the inventory-to-menu index map of the embedded ender menu. */
class StorageTransferPolicyTest {
    @Test
    void storageGoesToMainThenHotbar() {
        assertEquals(List.of(new Range(27, 54), new Range(54, 63)), StorageTransferPolicy.destinations(0, 27, false));
        assertEquals(List.of(new Range(9, 36), new Range(36, 45)), StorageTransferPolicy.destinations(8, 9, false));
    }

    @Test
    void storageItemsLeaveEvenWhenNestable() {
        assertEquals(List.of(new Range(54, 81), new Range(81, 90)), StorageTransferPolicy.destinations(53, 54, true));
    }

    @Test
    void playerSlotsGoToAccessibleStorageOnly() {
        assertEquals(List.of(new Range(0, 27)), StorageTransferPolicy.destinations(27, 27, false));
        assertEquals(List.of(new Range(0, 27)), StorageTransferPolicy.destinations(62, 27, false));
    }

    @Test
    void nestableItemsNeverEnterStorage() {
        assertEquals(List.of(), StorageTransferPolicy.destinations(30, 27, true));
    }

    @Test
    void indicesOutsideTheMenuMoveNothing() {
        assertEquals(List.of(), StorageTransferPolicy.destinations(-1, 27, false));
        assertEquals(List.of(), StorageTransferPolicy.destinations(63, 27, false));
    }

    @Test
    void swapsThatWouldMoveTheSourceAreRefused() {
        assertTrue(StorageTransferPolicy.refusesSwap(3, 3), "number key of the source's hotbar slot");
        assertFalse(StorageTransferPolicy.refusesSwap(4, 3), "another number key");
        assertTrue(StorageTransferPolicy.refusesSwap(40, 40), "offhand swap while the source is in the offhand");
        assertFalse(StorageTransferPolicy.refusesSwap(40, 3), "offhand swap while the source is elsewhere");
        assertFalse(StorageTransferPolicy.refusesSwap(3, -1), "worn source: nothing to protect");
        assertFalse(StorageTransferPolicy.refusesSwap(20, 20), "a main-inventory source is not reachable by number keys");
    }

    @Test
    void inventoryIndicesMapToMenuSlots() {
        assertEquals(27, StorageTransferPolicy.menuSlot(9, 27), "first main slot follows storage");
        assertEquals(53, StorageTransferPolicy.menuSlot(35, 27), "last main slot");
        assertEquals(54, StorageTransferPolicy.menuSlot(0, 27), "hotbar follows main");
        assertEquals(62, StorageTransferPolicy.menuSlot(8, 27), "last hotbar slot");
        assertEquals(-1, StorageTransferPolicy.menuSlot(40, 27), "offhand is not in the menu");
        assertEquals(-1, StorageTransferPolicy.menuSlot(-1, 27), "no source");
    }
}
