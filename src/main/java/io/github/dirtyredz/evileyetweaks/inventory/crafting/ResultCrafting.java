package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * Right-click on a crafting result crafts a full stack onto the cursor. It repeats the ordinary vanilla
 * left-click on the result slot, so the menu itself consumes inputs, returns remainders, fires crafting
 * events and stops when the cursor cannot take more.
 */
final class ResultCrafting {
    /** Upper bound on clicks per request (a 64-stack of single results). */
    private static final int MAX_CLICKS = 64;

    private ResultCrafting() {
    }

    static int craftStack(ServerPlayer player, CraftingGrid grid) {
        int clicks = 0;
        for (; clicks < MAX_CLICKS; clicks++) {
            ItemStack result = grid.menu().getSlot(grid.resultSlot()).getItem();
            ItemStack carried = grid.menu().getCarried();
            if (result.isEmpty()) {
                break;
            }
            if (!carried.isEmpty() && (!ItemStack.isSameItemSameComponents(carried, result)
                    || carried.getCount() + result.getCount() > carried.getMaxStackSize())) {
                break;
            }
            int before = carried.isEmpty() ? 0 : carried.getCount();
            grid.menu().clicked(grid.resultSlot(), 0, ClickType.PICKUP, player);
            if (grid.menu().getCarried().getCount() <= before) {
                break;
            }
        }
        if (clicks > 0) {
            grid.menu().broadcastChanges();
        }
        return clicks;
    }
}
