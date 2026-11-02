package io.github.dirtyredz.evileyetweaks.integration.dank;

import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.MenuDenyPolicy;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import tfar.dankstorage.inventory.DankInventory;
import tfar.dankstorage.inventory.DankSlot;
import tfar.dankstorage.inventory.LockedSlot;
import tfar.dankstorage.menu.DankMenu;
import tfar.dankstorage.world.DankInventoryForge;
import java.util.ArrayList;
import java.util.List;

/** Preserve ghost assignments and commit once without triggering intermediate auto-sorts. */
public record DankInventoryAccess(DankMenu menu, List<Slot> storage, List<Slot> main,
        List<ItemStack> ghosts, int capacity, boolean autoSort) implements StorageAccess {
    public static StorageAccess classify(ServerPlayer player, List<String> denied) {
        if (player.containerMenu.getClass() != DankMenu.class) return null;
        DankMenu menu = (DankMenu) player.containerMenu;
        if (MenuDenyPolicy.denied(BuiltInRegistries.MENU.getKey(menu.getType()).toString(), denied)) return null;
        DankInventory inventory = menu.dankInventory;
        if (inventory.getClass() != DankInventory.class && inventory.getClass() != DankInventoryForge.class) return null;
        int count = inventory.slotCount();
        if (count < 9 || count > 81 || count != menu.rows * 9 || menu.slots.size() != count + 37
                || menu.playerInventory != player.getInventory()) return null;
        var storage = new ArrayList<Slot>();
        var main = new ArrayList<Slot>();
        var ghosts = new ArrayList<ItemStack>();
        for (int i = 0; i < count + 36; i++) {
            Slot slot = menu.getSlot(i);
            if (!slot.isActive()) return null;
            if (i < count) {
                if (slot.getClass() != DankSlot.class || slot.getContainerSlot() != i
                        || slot.getItem() != inventory.getItemDank(i)) return null;
                storage.add(slot);
                ghosts.add(inventory.getGhostItem(i).copy());
            } else {
                int expected = i < count + 27 ? i - count + 9 : i - count - 27;
                if ((slot.getClass() != Slot.class && slot.getClass() != LockedSlot.class)
                        || slot.container != player.getInventory() || slot.getContainerSlot() != expected) return null;
                if (expected >= 9) main.add(slot);
            }
        }
        return new DankInventoryAccess(menu, List.copyOf(storage), List.copyOf(main), List.copyOf(ghosts),
                inventory.capacity, inventory.autoSort());
    }
    @Override public boolean unchanged() {
        if (capacity != menu.dankInventory.capacity || autoSort != menu.dankInventory.autoSort()
                || storage.size() != menu.dankInventory.slotCount()) return false;
        for (int i = 0; i < ghosts.size(); i++)
            if (!ItemStack.matches(ghosts.get(i), menu.dankInventory.getGhostItem(i))) return false;
        return true;
    }
    @Override public int capacity(Slot slot, ItemStack stack) {
        return storage.contains(slot) ? menu.dankInventory.getMaxStackSizeSensitive(stack) : StorageAccess.super.capacity(slot, stack);
    }
    @Override public boolean movable(Slot slot, ServerPlayer player) {
        return StorageAccess.super.movable(slot, player) && slot.getItem() != menu.bag;
    }
    @Override public void commit(List<Slot> slots, List<ItemStack> result) {
        NonNullList<ItemStack> contents = NonNullList.withSize(storage.size(), ItemStack.EMPTY);
        for (int i = 0; i < storage.size(); i++) contents.set(i, storage.get(i).getItem().copy());
        for (int i = 0; i < slots.size(); i++) {
            int index = storage.indexOf(slots.get(i));
            if (index >= 0) contents.set(index, result.get(i));
        }
        menu.dankInventory.setItemsDank(contents);
        menu.dankInventory.setDirty(false);
        for (int i = 0; i < slots.size(); i++) {
            if (!storage.contains(slots.get(i)) && !ItemStack.matches(result.get(i), slots.get(i).getItem()))
                slots.get(i).set(result.get(i));
        }
        // Caller invokes DankMenu.broadcastChanges, retaining its CustomSync extended-count path.
    }
}
