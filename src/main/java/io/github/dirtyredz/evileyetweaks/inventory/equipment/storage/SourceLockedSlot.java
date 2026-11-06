package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

/**
 * A player inventory slot in an embedded storage menu. The slot holding the open source item can neither be picked
 * up (covers pickup, THROW, QUICK_MOVE, PICKUP_ALL and SWAP out) nor placed into (covers swaps and drags onto it).
 */
public class SourceLockedSlot extends Slot {
    private final int lockedInventorySlot;

    public SourceLockedSlot(Inventory inventory, int index, int lockedInventorySlot) {
        super(inventory, index, 0, 0);
        this.lockedInventorySlot = lockedInventorySlot;
    }

    public boolean locked() {
        return getContainerSlot() == lockedInventorySlot;
    }

    @Override
    public boolean mayPickup(Player player) {
        return !locked() && super.mayPickup(player);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !locked() && super.mayPlace(stack);
    }
}
