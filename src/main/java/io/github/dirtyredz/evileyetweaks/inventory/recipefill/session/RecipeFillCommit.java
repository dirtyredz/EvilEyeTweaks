package io.github.dirtyredz.evileyetweaks.inventory.recipefill.session;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillAssembly;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes a complete fill plan. Every check runs before the first write: the menu is still the planned one with an empty
 * cursor, every menu slot still holds what was planned from, every changed slot accepts its new stack, and every carried
 * source is still bound to the same carrier and contents. Then the sources' withdrawals, the player slots and the grid
 * are written in that order and the crafting result is recomputed. A guard refuses a fill started from inside another
 * (a listener reacting to a write), so no fill can interleave with itself.
 */
public final class RecipeFillCommit {
    private static boolean active;

    private RecipeFillCommit() {
    }

    /** False (nothing written) when any preflight fails or a fill is already being written. */
    public static boolean commit(ServerPlayer player, RecipeFillAssembly.Prepared prepared, List<CarriedIngredientSource> sources) {
        if (active || prepared.external().size() != sources.size()) return false;
        active = true;
        try {
            var access = prepared.access();
            if (player.containerMenu != access.menu() || !access.menu().stillValid(player) || !access.menu().getCarried().isEmpty()) return false;
            List<ItemStack> gridAfter = prepared.gridAfter();
            List<ItemStack> playerAfter = prepared.playerAfter();
            if (!preflight(player, access.grid(), prepared.gridBefore(), gridAfter)) return false;
            if (!preflight(player, access.player(), prepared.playerBefore(), playerAfter)) return false;
            List<List<ItemStack>> externalAfter = prepared.externalAfter();
            List<Map<Integer, ItemStack>> withdrawals = new ArrayList<>();
            for (int s = 0; s < sources.size(); s++) {
                Map<Integer, ItemStack> changes = changes(prepared.external().get(s).contents(), externalAfter.get(s));
                if (!changes.isEmpty() && !sources.get(s).unchanged(player)) return false;
                withdrawals.add(changes);
            }
            for (int s = 0; s < sources.size(); s++) {
                if (!withdrawals.get(s).isEmpty()) sources.get(s).withdraw(withdrawals.get(s));
            }
            write(access.player(), playerAfter);
            write(access.grid(), gridAfter);
            access.menu().slotsChanged(access.container());
            access.menu().broadcastChanges();
            return true;
        } finally {
            active = false;
        }
    }

    private static boolean preflight(ServerPlayer player, List<Slot> slots, List<ItemStack> before, List<ItemStack> after) {
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (!ItemStack.matches(slot.getItem(), before.get(i))) return false;
            ItemStack next = after.get(i);
            if (ItemStack.matches(next, before.get(i))) continue;
            if (!before.get(i).isEmpty() && !slot.mayPickup(player)) return false;
            if (!next.isEmpty() && (!slot.mayPlace(next) || next.getCount() > Math.min(next.getMaxStackSize(), slot.getMaxStackSize(next)))) {
                return false;
            }
        }
        return true;
    }

    private static Map<Integer, ItemStack> changes(List<ItemStack> before, List<ItemStack> after) {
        Map<Integer, ItemStack> changes = new LinkedHashMap<>();
        for (int i = 0; i < before.size(); i++) {
            if (!ItemStack.matches(before.get(i), after.get(i))) changes.put(i, after.get(i).copy());
        }
        return changes;
    }

    private static void write(List<Slot> slots, List<ItemStack> after) {
        for (int i = 0; i < slots.size(); i++) {
            if (!ItemStack.matches(slots.get(i).getItem(), after.get(i))) slots.get(i).set(after.get(i).copy());
        }
    }
}
