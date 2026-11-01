package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Compress (nine or four of an item into its block form) and decompress (one item back into its parts)
 * using the server's real crafting recipes, inside the player's main inventory. Each craft consumes its
 * inputs, adds its result and returns recipe remainders; a craft whose result would not fit is not made,
 * so nothing is ever dropped or lost.
 */
public final class Compression {
    /** Most crafts one key press performs (a full inventory of one item compressed twice over). */
    private static final int MAX_CRAFTS = 36 * 64;

    private Compression() {
    }

    /** How much a key press processes. */
    public enum Scope { ONE, STACK, ALL }

    /** A matched recipe: what one craft consumes and makes. */
    record Plan(RecipeHolder<CraftingRecipe> recipe, CraftingInput input, int consumed, ItemStack result,
                NonNullList<ItemStack> remainders) {
    }

    /**
     * The compress recipe for {@code item}: a full 3x3 grid of it first, then 2x2; results that are the
     * same item, denylisted or empty are skipped.
     */
    @Nullable
    static Plan compressPlan(Level level, ItemStack item, Set<String> denylist) {
        for (int size : new int[]{3, 2}) {
            Plan plan = plan(level, item, size, size);
            if (plan != null && !ItemStack.isSameItem(plan.result(), item)
                    && !denylist.contains(BuiltInRegistries.ITEM.getKey(plan.result().getItem()).toString())) {
                return plan;
            }
        }
        return null;
    }

    /** The decompress recipe for {@code item}: one item alone in the grid, making more than one of something else. */
    @Nullable
    static Plan decompressPlan(Level level, ItemStack item) {
        Plan plan = plan(level, item, 1, 1);
        return plan != null && plan.result().getCount() > 1 && !ItemStack.isSameItem(plan.result(), item) ? plan : null;
    }

    @Nullable
    private static Plan plan(Level level, ItemStack item, int width, int height) {
        List<ItemStack> cells = new ArrayList<>(Collections.nCopies(width * height, item.copyWithCount(1)));
        CraftingInput input = CraftingInput.of(width, height, cells);
        Optional<RecipeHolder<CraftingRecipe>> found = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (found.isEmpty()) {
            return null;
        }
        ItemStack result = found.get().value().assemble(input, level.registryAccess());
        if (result.isEmpty()) {
            return null;
        }
        return new Plan(found.get(), input, width * height, result, found.get().value().getRemainingItems(input));
    }

    /**
     * Crafts with {@code plan} from the item in {@code source}: {@link Scope#ONE} once, {@link Scope#STACK}
     * from that slot's stack only, {@link Scope#ALL} from every main-inventory stack of the same item.
     *
     * @return how many crafts were made
     */
    static int craft(ServerPlayer player, Slot source, Plan plan, Scope scope) {
        Inventory inventory = player.getInventory();
        ItemStack kind = source.getItem().copyWithCount(1);
        int available = scope == Scope.ALL ? countInMain(inventory, kind) : source.getItem().getCount();
        int crafts = available / plan.consumed();
        if (scope == Scope.ONE) {
            crafts = Math.min(crafts, 1);
        }
        crafts = Math.min(crafts, MAX_CRAFTS);
        int made = 0;
        for (; made < crafts; made++) {
            // Take the inputs first so the freed space counts towards fitting the result.
            List<ItemStack> taken = scope == Scope.ALL
                    ? takeFromMain(inventory, kind, plan.consumed())
                    : List.of(source.remove(plan.consumed()));
            if (!fits(inventory, plan)) {
                putBack(inventory, source, scope, taken);
                break;
            }
            ItemStack result = plan.result().copy();
            if (!inventory.add(result) || !result.isEmpty()) {
                // fits() said there was room; never lose the rest if another slot rule disagreed.
                inventory.placeItemBackInInventory(result);
            }
            for (ItemStack remainder : plan.remainders()) {
                if (!remainder.isEmpty()) {
                    inventory.placeItemBackInInventory(remainder.copy());
                }
            }
        }
        if (made > 0) {
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
        }
        return made;
    }

    /** Returns the inputs of a craft that was not made: to the source slot, or merged back for ALL. */
    private static void putBack(Inventory inventory, Slot source, Scope scope, List<ItemStack> taken) {
        for (ItemStack back : taken) {
            if (scope != Scope.ALL && source.getItem().isEmpty()) {
                source.set(back);
            } else if (scope != Scope.ALL) {
                source.getItem().grow(back.getCount());
                source.setChanged();
            } else {
                inventory.placeItemBackInInventory(back);
            }
        }
    }

    private static int countInMain(Inventory inventory, ItemStack kind) {
        int total = 0;
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, kind)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Removes {@code amount} of {@code kind} from the main inventory, last slots first so the hotbar keeps its stacks longest. */
    private static List<ItemStack> takeFromMain(Inventory inventory, ItemStack kind, int amount) {
        List<ItemStack> taken = new ArrayList<>();
        for (int i = Inventory.INVENTORY_SIZE - 1; i >= 0 && amount > 0; i--) {
            ItemStack stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, kind)) {
                ItemStack part = inventory.removeItem(i, Math.min(amount, stack.getCount()));
                amount -= part.getCount();
                taken.add(part);
            }
        }
        return taken;
    }

    /** Whether the result and all remainders fit into the main inventory as it is now. */
    private static boolean fits(Inventory inventory, Plan plan) {
        List<ItemStack> incoming = new ArrayList<>();
        incoming.add(plan.result());
        for (ItemStack remainder : plan.remainders()) {
            if (!remainder.isEmpty()) {
                incoming.add(remainder);
            }
        }
        int[] room = new int[Inventory.INVENTORY_SIZE];
        ItemStack[] content = new ItemStack[Inventory.INVENTORY_SIZE];
        for (int i = 0; i < room.length; i++) {
            content[i] = inventory.getItem(i);
            room[i] = content[i].isEmpty() ? -1 : Math.max(0, inventory.getMaxStackSize(content[i]) - content[i].getCount());
        }
        for (ItemStack stack : incoming) {
            int left = stack.getCount();
            for (int i = 0; i < room.length && left > 0; i++) {
                if (room[i] > 0 && ItemStack.isSameItemSameComponents(content[i], stack)) {
                    int add = Math.min(room[i], left);
                    room[i] -= add;
                    left -= add;
                }
            }
            for (int i = 0; i < room.length && left > 0; i++) {
                if (room[i] == -1) {
                    int add = Math.min(stack.getMaxStackSize(), left);
                    room[i] = stack.getMaxStackSize() - add;
                    content[i] = stack;
                    left -= add;
                }
            }
            if (left > 0) {
                return false;
            }
        }
        return true;
    }
}
