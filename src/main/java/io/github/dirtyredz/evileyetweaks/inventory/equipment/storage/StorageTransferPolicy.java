package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import java.util.List;

/**
 * Pure routing for the embedded ender menu (storage slots first, then 27 main and 9 hotbar slots). Shift-click from
 * storage goes to the main inventory, then the hotbar; from the player it goes to storage, where
 * {@code moveItemStackTo} merges before filling empty slots. Nestable storage items never enter storage, and the source
 * item is protected from number-key and offhand swaps.
 */
public final class StorageTransferPolicy {
    public static final int MAIN_SLOTS = 27;
    public static final int HOTBAR_SLOTS = 9;
    /** The vanilla SWAP button that targets the offhand. */
    public static final int OFFHAND_BUTTON = 40;

    public record Range(int start, int end) {
    }

    private StorageTransferPolicy() {
    }

    /** Destinations for a shift-click on menu {@code index}; empty when nothing may move (vanilla's loop then stops). */
    public static List<Range> destinations(int index, int capacity, boolean nestable) {
        int main = capacity;
        int hotbar = capacity + MAIN_SLOTS;
        int end = hotbar + HOTBAR_SLOTS;
        if (index < 0 || index >= end) {
            return List.of();
        }
        if (index < capacity) {
            return List.of(new Range(main, hotbar), new Range(hotbar, end));
        }
        return nestable ? List.of() : List.of(new Range(0, capacity));
    }

    /** True when a number-key or offhand SWAP would move the protected source item. */
    public static boolean refusesSwap(int button, int lockedInventorySlot) {
        if (lockedInventorySlot < 0) {
            return false;
        }
        return button == lockedInventorySlot && button < HOTBAR_SLOTS
                || button == OFFHAND_BUTTON && lockedInventorySlot == OFFHAND_BUTTON;
    }

    /** Menu index of player inventory index {@code inventorySlot} (0..35), or -1 when the menu does not show it. */
    public static int menuSlot(int inventorySlot, int capacity) {
        if (inventorySlot >= HOTBAR_SLOTS && inventorySlot < HOTBAR_SLOTS + MAIN_SLOTS) {
            return capacity + inventorySlot - HOTBAR_SLOTS;
        }
        if (inventorySlot >= 0 && inventorySlot < HOTBAR_SLOTS) {
            return capacity + MAIN_SLOTS + inventorySlot;
        }
        return -1;
    }
}
