package io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The crafting grid of a menu a recipe fill may write to, or nothing. Only three menus qualify, by exact class: the
 * crafting table ({@link CraftingMenu}), the player's own {@link InventoryMenu} and the equipment panel's
 * {@link EquipmentMenu} (with its Curios subclass). Any other menu, a subclass of the vanilla ones included, keeps the
 * recipe viewer's own handling. Works on both sides: the client preview and the server fill read the same slots.
 *
 * @param grid   the crafting input slots, row-major
 * @param player the player's main inventory (9-35) then hotbar (0-8): withdrawal order and where displaced items go;
 *               armour, offhand, cosmetic and curio slots never appear
 */
public record CraftingMenuAccess(AbstractContainerMenu menu, CraftingContainer container, int width, int height, List<Slot> grid,
                                 Slot result, List<Slot> player) {
    public CraftingMenuAccess {
        grid = List.copyOf(grid);
        player = List.copyOf(player);
    }

    /** True for the menu classes a fill may target; says nothing about the slots yet. */
    public static boolean supported(AbstractContainerMenu menu) {
        return menu != null && (menu.getClass() == CraftingMenu.class || menu.getClass() == InventoryMenu.class
                || menu instanceof EquipmentMenu);
    }

    /** The grid of {@code player}'s open menu, or null when the menu is not one of the supported ones. */
    public static CraftingMenuAccess of(Player player) {
        return of(player, player.containerMenu);
    }

    public static CraftingMenuAccess of(Player player, AbstractContainerMenu menu) {
        if (!supported(menu)) return null;
        CraftingContainer container = null;
        Slot result = null;
        List<Slot> grid = new ArrayList<>();
        List<Slot> main = new ArrayList<>();
        List<Slot> hotbar = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (Slot slot : menu.slots) {
            Container owner = slot.container;
            if (slot instanceof ResultSlot) {
                if (result != null) return null;
                result = slot;
            } else if (owner instanceof CraftingContainer crafting) {
                if (container != null && container != crafting) return null;
                container = crafting;
                grid.add(slot);
            } else if (owner == inventory && slot.getContainerSlot() >= 0 && slot.getContainerSlot() < Inventory.INVENTORY_SIZE) {
                (slot.getContainerSlot() < Inventory.getSelectionSize() ? hotbar : main).add(slot);
            }
        }
        if (container == null || result == null || grid.size() != container.getWidth() * container.getHeight()) return null;
        grid.sort(Comparator.comparingInt(Slot::getContainerSlot));
        for (int i = 0; i < grid.size(); i++) if (grid.get(i).getContainerSlot() != i) return null;
        if (main.size() + hotbar.size() != Inventory.INVENTORY_SIZE) return null;
        main.sort(Comparator.comparingInt(Slot::getContainerSlot));
        hotbar.sort(Comparator.comparingInt(Slot::getContainerSlot));
        List<Slot> playerSlots = new ArrayList<>(main);
        playerSlots.addAll(hotbar);
        return new CraftingMenuAccess(menu, container, container.getWidth(), container.getHeight(), grid, result, playerSlots);
    }
}
