package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillFacts;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlanner;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.CraftingRecipeLayout;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Turns live slots into planner facts and the plan back into stacks. Shared by the server fill and the client preview,
 * so both judge a recipe by the same rules: stack keys are full item/component identities, capacities come from each
 * slot's own {@code mayPlace} and limits, and carried storage is withdrawal-only. Copies everything; mutates nothing.
 */
public final class RecipeFillAssembly {
    /** One carried storage's slots as the planner sees them: copies, plus which may give up items. */
    public record External(List<ItemStack> contents, IntPredicate withdrawable) {
        public External {
            contents = contents.stream().map(ItemStack::copy).toList();
        }
    }

    /**
     * A planned fill and everything needed to check and write it.
     *
     * @param gridBefore   copies of the grid at planning time, parallel to {@code access.grid()}
     * @param playerBefore copies of the player slots at planning time, parallel to {@code access.player()}
     */
    public record Prepared(CraftingMenuAccess access, List<ItemStack> gridBefore, List<ItemStack> playerBefore, List<External> external,
                           Map<InventoryStackKey, ItemStack> prototypes, RecipeFillPlan<InventoryStackKey> plan) {
        public List<ItemStack> gridAfter() {
            return stacks(plan.grid());
        }

        public List<ItemStack> playerAfter() {
            return stacks(plan.player());
        }

        /** The remaining stacks of each external source, parallel to {@link #external()}. */
        public List<List<ItemStack>> externalAfter() {
            List<ItemStack> flat = stacks(plan.external());
            List<List<ItemStack>> grouped = new ArrayList<>();
            int offset = 0;
            for (External source : external) {
                grouped.add(flat.subList(offset, offset + source.contents().size()));
                offset += source.contents().size();
            }
            return grouped;
        }

        private List<ItemStack> stacks(List<InventoryPlan.Stack<InventoryStackKey>> planned) {
            List<ItemStack> stacks = new ArrayList<>();
            for (InventoryPlan.Stack<InventoryStackKey> stack : planned) {
                stacks.add(stack.isEmpty() ? ItemStack.EMPTY : prototypes.get(stack.key()).copyWithCount(Math.toIntExact(stack.count())));
            }
            return stacks;
        }
    }

    private RecipeFillAssembly() {
    }

    /**
     * Plans a fill of {@code layout} into {@code access}'s grid.
     *
     * @param lockedInventory player inventory indices (0..35) that hold a carrier and must not move
     * @param add             batches to add, or {@link RecipeFillFacts#MAX}
     */
    public static Prepared prepare(Player player, CraftingMenuAccess access, CraftingRecipeLayout layout, List<External> external,
                                   Set<Integer> lockedInventory, long add) {
        List<ItemStack> gridBefore = access.grid().stream().map(slot -> slot.getItem().copy()).toList();
        List<ItemStack> playerBefore = access.player().stream().map(slot -> slot.getItem().copy()).toList();
        Map<InventoryStackKey, ItemStack> prototypes = new LinkedHashMap<>();
        gridBefore.forEach(stack -> remember(prototypes, stack));
        playerBefore.forEach(stack -> remember(prototypes, stack));
        external.forEach(source -> source.contents().forEach(stack -> remember(prototypes, stack)));

        int index = 0;
        List<InventoryPlan.Slot<InventoryStackKey>> grid = new ArrayList<>();
        for (int i = 0; i < access.grid().size(); i++) {
            Slot slot = access.grid().get(i);
            grid.add(new InventoryPlan.Slot<>(index++, stack(gridBefore.get(i)), slot.mayPickup(player), capacities(slot, prototypes)));
        }
        List<InventoryPlan.Slot<InventoryStackKey>> inventory = new ArrayList<>();
        for (int i = 0; i < access.player().size(); i++) {
            Slot slot = access.player().get(i);
            boolean movable = slot.isActive() && slot.mayPickup(player) && !lockedInventory.contains(slot.getContainerSlot());
            inventory.add(new InventoryPlan.Slot<>(index++, stack(playerBefore.get(i)), movable, capacities(slot, prototypes)));
        }
        List<InventoryPlan.Slot<InventoryStackKey>> carried = new ArrayList<>();
        for (External source : external) {
            for (int i = 0; i < source.contents().size(); i++) {
                ItemStack stack = source.contents().get(i);
                carried.add(new InventoryPlan.Slot<>(index++, stack(stack), !stack.isEmpty() && source.withdrawable().test(i), Map.of()));
            }
        }
        List<Set<InventoryStackKey>> cells = new ArrayList<>();
        for (int cell = 0; cell < access.grid().size(); cell++) {
            Set<InventoryStackKey> accepted = new HashSet<>();
            if (layout.required(cell)) {
                for (Map.Entry<InventoryStackKey, ItemStack> entry : prototypes.entrySet()) {
                    if (layout.accepts(cell, entry.getValue())) accepted.add(entry.getKey());
                }
                // Empty planner cells mean intentionally blank, never a missing required ingredient.
                if (accepted.isEmpty()) {
                    return new Prepared(access, gridBefore, playerBefore, List.copyOf(external), Map.copyOf(prototypes),
                            new RecipeFillPlan<>(RecipeFillPlan.Outcome.MISSING, 0, null, null, null));
                }
            }
            cells.add(accepted);
        }
        RecipeFillPlan<InventoryStackKey> plan = RecipeFillPlanner.plan(RecipeFillFacts.of(cells, grid, inventory, carried, add));
        return new Prepared(access, gridBefore, playerBefore, List.copyOf(external), Map.copyOf(prototypes), plan);
    }

    private static void remember(Map<InventoryStackKey, ItemStack> prototypes, ItemStack stack) {
        if (!stack.isEmpty()) prototypes.putIfAbsent(InventoryStackKey.of(stack, false), stack.copyWithCount(1));
    }

    private static InventoryPlan.Stack<InventoryStackKey> stack(ItemStack stack) {
        return stack.isEmpty() ? InventoryPlan.Stack.empty() : new InventoryPlan.Stack<>(InventoryStackKey.of(stack, false), stack.getCount());
    }

    /** What the slot accepts of each key, intersected with the item's own stack size. */
    private static Map<InventoryStackKey, Long> capacities(Slot slot, Map<InventoryStackKey, ItemStack> prototypes) {
        Map<InventoryStackKey, Long> capacities = new HashMap<>();
        prototypes.forEach((key, sample) -> {
            if (slot.mayPlace(sample)) capacities.put(key, (long) Math.min(sample.getMaxStackSize(), slot.getMaxStackSize(sample)));
        });
        return capacities;
    }
}
