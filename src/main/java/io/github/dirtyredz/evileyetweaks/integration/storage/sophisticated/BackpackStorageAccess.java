package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;

import java.util.ArrayList;
import java.util.List;

/**
 * The embedded backpack's storage for the action rail's sort and transfer. Storage is every accessible storage slot
 * (infinite and inaccessible slots stay out); main is the player's 27 main slots in inventory order. A storage slot's
 * capacity is the backpack's own limit (stack upgrades raise it past 64), and the storage sort is Sophisticated's own
 * ({@code IStorageWrapper.sort} through the menu), so no-sort slots, memorised slots and the backpack's sort order are
 * honoured. Transfers go through the shared planner and write slots through Sophisticated's slot handler.
 */
record BackpackStorageAccess(BackpackContainer menu, List<Slot> storage, List<Slot> main) implements StorageAccess {
    BackpackStorageAccess {
        storage = List.copyOf(storage);
        main = List.copyOf(main);
    }

    /** The backpack menu's storage, or null when its storage or player block is not what this reads. */
    static BackpackStorageAccess of(BackpackContainer menu, ServerPlayer player) {
        List<Slot> storage = new ArrayList<>();
        Slot[] main = new Slot[27];
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.getSlot(i);
            if (menu.isStorageInventorySlot(i)) {
                if (!menu.isInfiniteSlot(i) && !menu.isInaccessibleSlot(i) && slot.isActive()) {
                    storage.add(slot);
                }
            } else if (slot.container == player.getInventory() && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36) {
                main[slot.getContainerSlot() - 9] = slot;
            }
        }
        for (Slot slot : main) {
            if (slot == null) {
                return null;
            }
        }
        return storage.isEmpty() ? null : new BackpackStorageAccess(menu, storage, List.of(main));
    }

    @Override
    public int capacity(Slot slot, ItemStack stack) {
        return storage.contains(slot) ? slot.getMaxStackSize(stack) : StorageAccess.super.capacity(slot, stack);
    }

    @Override
    public Runnable nativeStorageSort() {
        return menu::sort;
    }
}
