package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Refill last": remembers the grid pattern of each player's latest craft (server side, when the result
 * is taken, before the inputs are consumed) and refills a grid of the same size from the player's main
 * inventory. Cells holding something else are left alone. Session state only; cleared on log-out.
 */
public final class LastCraft {
    private static final Map<UUID, Pattern> LAST = new ConcurrentHashMap<>();
    /** Rounds a stack refill may take (a full stack in every cell). */
    private static final int MAX_ROUNDS = 64;

    private LastCraft() {
    }

    /** One remembered grid: a single-item copy per cell, empty cells as {@link ItemStack#EMPTY}. */
    record Pattern(int width, int height, List<ItemStack> cells) {
    }

    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getInventory() instanceof CraftingContainer grid) {
            List<ItemStack> cells = new ArrayList<>(grid.getContainerSize());
            boolean any = false;
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack stack = grid.getItem(i);
                cells.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
                any |= !stack.isEmpty();
            }
            if (any) {
                LAST.put(player.getUUID(), new Pattern(grid.getWidth(), grid.getHeight(), List.copyOf(cells)));
            }
        }
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    /** Test hook: forget every remembered pattern. */
    public static void clearAll() {
        LAST.clear();
    }

    /**
     * Places one item per patterned cell ({@code fullStacks}: keeps adding rounds until nothing more moves).
     *
     * @return items moved into the grid
     */
    static int refill(ServerPlayer player, CraftingGrid grid, boolean fullStacks) {
        Pattern pattern = LAST.get(player.getUUID());
        if (pattern == null || pattern.width() != grid.width() || pattern.height() != grid.height()) {
            return 0;
        }
        Inventory inventory = player.getInventory();
        int moved = 0;
        for (int round = 0; round < (fullStacks ? MAX_ROUNDS : 1); round++) {
            int thisRound = 0;
            for (int cell = 0; cell < grid.size(); cell++) {
                ItemStack want = pattern.cells().get(cell);
                if (want.isEmpty()) {
                    continue;
                }
                ItemStack current = grid.item(cell);
                if (!current.isEmpty() && (!ItemStack.isSameItemSameComponents(current, want)
                        || current.getCount() >= Math.min(current.getMaxStackSize(), grid.slot(cell).getMaxStackSize(current)))) {
                    continue;
                }
                ItemStack taken = takeOne(inventory, want);
                if (taken.isEmpty()) {
                    continue;
                }
                if (current.isEmpty()) {
                    grid.slot(cell).set(taken);
                } else {
                    current.grow(1);
                    grid.slot(cell).setChanged();
                }
                thisRound++;
            }
            moved += thisRound;
            if (thisRound == 0) {
                break;
            }
        }
        if (moved > 0) {
            grid.changed();
        }
        return moved;
    }

    /** One matching item from the main inventory, last slots first. */
    private static ItemStack takeOne(Inventory inventory, ItemStack want) {
        for (int i = Inventory.INVENTORY_SIZE - 1; i >= 0; i--) {
            if (ItemStack.isSameItemSameComponents(inventory.getItem(i), want)) {
                return inventory.removeItem(i, 1);
            }
        }
        return ItemStack.EMPTY;
    }
}
