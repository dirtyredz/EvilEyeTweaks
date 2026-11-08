package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * Read-only item handler over a synced Dank snapshot. Exists so client-side availability checks that scan the player's
 * inventory through the item handler capability (Building Gadgets 2's preview colouring) see what the server holds.
 * Every write is refused: the server stays the only authority and performs the real extraction.
 */
public final class RemoteDankHandler implements IItemHandler {
    private final List<ItemStack> stacks;

    public RemoteDankHandler(List<ItemStack> stacks) {
        this.stacks = stacks;
    }

    @Override
    public int getSlots() {
        return stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
