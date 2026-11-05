package io.github.dirtyredz.evileyetweaks.inventory.actions;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One server-owned snapshot of a player's open menu: the menu object, its classified storage, the token that
 * names it and a copy of every slot. Also the shared fact-gathering and commit steps of the actions built on it
 * (transfer, sort), so neither feature depends on the other.
 */
public record SnapshotSession(AbstractContainerMenu menu, StorageAccess access, long token, List<ItemStack> before) {
    static SnapshotSession capture(ServerPlayer player, StorageAccess access, long token) {
        List<ItemStack> before = player.containerMenu.slots.stream().map(slot -> slot.getItem().copy()).toList();
        return new SnapshotSession(player.containerMenu, access, token, before);
    }

    /** True while the live menu, every slot, the classified storage and its topology still match this snapshot. */
    public boolean matches(ServerPlayer player) {
        if (menu != player.containerMenu || before.size() != player.containerMenu.slots.size()) return false;
        for (int i = 0; i < before.size(); i++) {
            if (!ItemStack.matches(before.get(i), player.containerMenu.getSlot(i).getItem())) return false;
        }
        StorageAccess current = StorageAccess.classify(player, TweaksConfig.inventoryActions().deniedMenus());
        return current != null && current.storage().equals(access.storage())
                && current.main().equals(access.main()) && access.unchanged();
    }

    /** One copied stack per distinct stack key found in {@code slots}; the sole source of items a commit may write. */
    public static Map<InventoryStackKey, ItemStack> prototypesOf(Collection<Slot> slots) {
        Map<InventoryStackKey, ItemStack> prototypes = new HashMap<>();
        for (Slot slot : slots) {
            if (!slot.getItem().isEmpty()) prototypes.put(InventoryStackKey.of(slot.getItem(), false), slot.getItem().copy());
        }
        return prototypes;
    }

    /** Planner facts for {@code slots}: current stack, whether it may move, and per-prototype capacity. */
    public List<InventoryPlan.Slot<InventoryStackKey>> facts(ServerPlayer player, List<Slot> slots,
            Map<InventoryStackKey, ItemStack> prototypes) {
        var result = new ArrayList<InventoryPlan.Slot<InventoryStackKey>>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            Map<InventoryStackKey, Long> capacities = new HashMap<>();
            prototypes.forEach((key, sample) -> {
                if (slot.mayPlace(sample)) capacities.put(key, (long) access.capacity(slot, sample));
            });
            result.add(new InventoryPlan.Slot<>(slot.index, stack.isEmpty() ? InventoryPlan.Stack.empty()
                    : new InventoryPlan.Stack<>(InventoryStackKey.of(stack, false), stack.getCount()),
                    access.movable(slot, player), capacities));
        }
        return result;
    }

    /**
     * Preflight every changed slot against the live menu, re-check the snapshot, then write the whole result.
     * All-or-nothing: any failed check returns false before the first write.
     */
    public boolean commit(ServerPlayer player, List<Slot> slots, List<InventoryPlan.Stack<InventoryStackKey>> planned,
            Map<InventoryStackKey, ItemStack> prototypes) {
        List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            var value = planned.get(i);
            ItemStack next = value.isEmpty() ? ItemStack.EMPTY : prototypes.get(value.key()).copyWithCount(Math.toIntExact(value.count()));
            Slot slot = slots.get(i);
            if (!ItemStack.matches(next, slot.getItem())) {
                if (!access.movable(slot, player)) return false;
                if (!next.isEmpty() && (!slot.mayPlace(next) || next.getCount() > access.capacity(slot, next))) return false;
            }
            result.add(next);
        }
        if (!matches(player)) return false;
        access.commit(slots, result);
        player.containerMenu.broadcastChanges();
        return true;
    }
}
