package io.github.dirtyredz.evileyetweaks.inventory.actions;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Copied item/component identity shared by live inventory planners; counts remain separate. */
public record InventoryStackKey(Item item, DataComponentMap components) {
    public static InventoryStackKey of(ItemStack stack, boolean ignoreDamage) {
        ItemStack copy = stack.copy();
        if (ignoreDamage) copy.remove(DataComponents.DAMAGE);
        return new InventoryStackKey(copy.getItem(), copy.getComponents());
    }
}
