package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Rotate, balance, spread and clear on a menu's crafting grid. Rearrangements move items between the
 * grid's own cells ({@link GridArrangement} keeps every total); clearing moves them into the player's
 * inventory, and only a force-clear drops what does not fit.
 */
public final class GridOperations {
    private GridOperations() {
    }

    public static void rotate(CraftingGrid grid, boolean clockwise) {
        grid.write(GridArrangement.permute(grid.cells(), GridArrangement.rotation(grid.width(), grid.height(), clockwise)));
    }

    public static void balance(CraftingGrid grid) {
        grid.write(GridArrangement.balance(grid.cells(), grid.container().getMaxStackSize()));
    }

    public static void spread(CraftingGrid grid) {
        grid.write(GridArrangement.spread(grid.cells(), grid.container().getMaxStackSize()));
    }

    /** Moves each grid stack into the inventory; with {@code force}, drops what does not fit. */
    public static void clear(CraftingGrid grid, ServerPlayer player, boolean force) {
        for (int cell = 0; cell < grid.size(); cell++) {
            ItemStack stack = grid.item(cell);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack moving = stack.copy();
            player.getInventory().add(moving);
            if (!moving.isEmpty() && force) {
                player.drop(moving, false);
                moving = ItemStack.EMPTY;
            }
            grid.slot(cell).set(moving);
        }
        grid.changed();
        player.inventoryMenu.broadcastChanges();
    }
}
