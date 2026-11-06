package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.item.ItemStack;

/**
 * Moves the authoritative cursor from one panel menu to the next. The stack is taken from whatever menu is open
 * before it closes (so its {@code removed} cleanup never drops or stows it) and installed on the menu that opened,
 * or returned to the inventory when nothing opened. Shared by the equipment menu and every storage tab.
 */
public final class EquipmentMenuHandoff {
    private EquipmentMenuHandoff() {
    }

    /** Takes the open menu's cursor stack, leaving the cursor empty. */
    public static ItemStack takeCarried(ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            menu.setCarried(ItemStack.EMPTY);
        }
        return carried;
    }

    /** Installs {@code carried} on the menu that is now open when {@code opened}, else returns it to the inventory. */
    public static void deliver(ServerPlayer player, ItemStack carried, boolean opened) {
        if (carried.isEmpty()) {
            return;
        }
        if (opened && player.containerMenu != player.inventoryMenu) {
            player.containerMenu.setCarried(carried);
        } else {
            player.getInventory().placeItemBackInInventory(carried);
        }
    }

    /**
     * A provider whose opening does not tell the client to close the current screen first: switching panel tabs
     * replaces the screen directly, so the cursor and mouse position stay put.
     */
    public static MenuProvider seamless(MenuConstructor constructor, Component title) {
        return new Seamless(constructor, title);
    }

    private record Seamless(MenuConstructor constructor, Component title) implements MenuProvider {
        @Override
        public Component getDisplayName() {
            return title;
        }

        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
            return constructor.createMenu(containerId, inventory, player);
        }

        @Override
        public boolean shouldTriggerClientSideContainerClosingOnOpen() {
            return false;
        }
    }
}
