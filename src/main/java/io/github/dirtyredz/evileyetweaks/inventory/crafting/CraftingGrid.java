package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.inventory.crafting.GridArrangement.Cell;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The crafting grid of an open menu: every slot backed by a {@link CraftingContainer} (crafting table,
 * player inventory and modded menus built the same way) and the matching {@link ResultSlot}. Menu slot
 * indices are kept in grid order (row-major), so rearrangements map one to one.
 *
 * @param menu        the open menu
 * @param container   the crafting container
 * @param width       grid width
 * @param height      grid height
 * @param gridSlots   menu slot index per grid cell (row-major); {@code -1} if the menu hides a cell
 * @param resultSlot  menu slot index of the result, or {@code -1}
 */
public record CraftingGrid(AbstractContainerMenu menu, CraftingContainer container, int width, int height,
                           int[] gridSlots, int resultSlot) {

    /** The grid of {@code menu}, or {@code null} when it has none (or more than one container). */
    @Nullable
    public static CraftingGrid of(AbstractContainerMenu menu) {
        CraftingContainer found = null;
        int result = -1;
        for (Slot slot : menu.slots) {
            if (slot instanceof ResultSlot) {
                result = slot.index;
            } else if (slot.container instanceof CraftingContainer crafting) {
                if (found != null && found != crafting) {
                    return null;
                }
                found = crafting;
            }
        }
        if (found == null) {
            return null;
        }
        int[] cells = new int[found.getWidth() * found.getHeight()];
        java.util.Arrays.fill(cells, -1);
        for (Slot slot : menu.slots) {
            if (slot.container == found && !(slot instanceof ResultSlot)) {
                int cell = slot.getContainerSlot();
                if (cell >= 0 && cell < cells.length) {
                    cells[cell] = slot.index;
                }
            }
        }
        for (int cell : cells) {
            if (cell < 0) {
                return null;
            }
        }
        return new CraftingGrid(menu, found, found.getWidth(), found.getHeight(), cells, result);
    }

    public int size() {
        return gridSlots.length;
    }

    public Slot slot(int cell) {
        return menu.getSlot(gridSlots[cell]);
    }

    public ItemStack item(int cell) {
        return slot(cell).getItem();
    }

    /** True if {@code menuSlot} is one of the player's main inventory or hotbar slots in this menu. */
    public static boolean isPlayerSlot(Slot slot, Player player) {
        return slot.container instanceof Inventory inventory && inventory.player == player
                && slot.getContainerSlot() < Inventory.INVENTORY_SIZE;
    }

    /** Snapshot as pure cells keyed by item and components. */
    public List<Cell> cells() {
        List<Cell> cells = new ArrayList<>(size());
        for (int i = 0; i < size(); i++) {
            ItemStack stack = item(i);
            cells.add(stack.isEmpty() ? Cell.EMPTY : new Cell(new StackKey(stack), stack.getCount()));
        }
        return cells;
    }

    /** Writes {@code cells} back; kinds must come from {@link #cells()} of this grid. */
    public void write(List<Cell> cells) {
        for (int i = 0; i < size(); i++) {
            Cell cell = cells.get(i);
            slot(i).set(cell.isEmpty() ? ItemStack.EMPTY : ((StackKey) cell.kind()).stack().copyWithCount(cell.count()));
        }
        changed();
    }

    /** Lets the menu recompute its result and sync to the client. */
    public void changed() {
        menu.slotsChanged(container);
        menu.broadcastChanges();
    }

    /** Equality on item and component patch, so stacks that would merge share a key. */
    public record StackKey(ItemStack stack) {
        public StackKey {
            stack = stack.copyWithCount(1);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StackKey key && ItemStack.isSameItemSameComponents(stack, key.stack);
        }

        @Override
        public int hashCode() {
            return Objects.hash(stack.getItem(), stack.getComponentsPatch());
        }
    }
}
