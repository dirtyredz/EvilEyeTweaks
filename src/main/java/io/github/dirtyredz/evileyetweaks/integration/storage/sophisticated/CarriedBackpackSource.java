package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The selected carried backpack as a withdrawal-only recipe ingredient source. Bound to the backpack stack object, its
 * place ({@link BackpackDiscovery}), its wrapper and inventory handler; never constructs a menu.
 *
 * <ul>
 *   <li>A backpack without a contents id has never been opened and is empty; it is skipped rather than given storage.
 *       Linked-storage endpoints are skipped (their writes go to another host).</li>
 *   <li>A slot gives up items only when it is accessible, not infinite, in Sophisticated's default (plain physical)
 *       partition, and a simulated one-item extraction succeeds (the native pickup rule). Stack upgrades only raise how
 *       much a slot holds; such slots stay withdrawable and oversized stacks are left with their remainder.</li>
 *   <li>Withdrawals are written with {@code InventoryHandler.setSlotStacks}: every slot is set before any change listener
 *       runs, and no extraction or slot-change upgrade fires, so the write cannot be observed half done.</li>
 * </ul>
 */
final class CarriedBackpackSource implements CarriedIngredientSource {
    private final BackpackDiscovery.Found found;
    private final IBackpackWrapper wrapper;
    private final InventoryHandler handler;
    private final List<ItemStack> contents;
    private final boolean[] withdrawable;

    private CarriedBackpackSource(BackpackDiscovery.Found found, IBackpackWrapper wrapper, InventoryHandler handler) {
        this.found = found;
        this.wrapper = wrapper;
        this.handler = handler;
        this.contents = copy(handler);
        this.withdrawable = rules(handler);
    }

    /** The source over the player's selected backpack, or null when there is none to read. */
    static CarriedIngredientSource bind(ServerPlayer player) {
        BackpackDiscovery.Found found = BackpackDiscovery.first(player);
        if (found == null || !usable(found.stack())) return null;
        IBackpackWrapper wrapper = BackpackWrapper.fromStack(found.stack());
        if (wrapper.getContentsUuid().isEmpty()) return null;
        return new CarriedBackpackSource(found, wrapper, wrapper.getInventoryHandler());
    }

    private static boolean usable(ItemStack stack) {
        return BackpackStorageAdapter.isBackpack(stack) && stack.has(ModCoreDataComponents.STORAGE_UUID.get())
                && !stack.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());
    }

    private static List<ItemStack> copy(InventoryHandler handler) {
        List<ItemStack> copies = new ArrayList<>();
        for (int i = 0; i < handler.getSlots(); i++) copies.add(handler.getStackInSlot(i).copy());
        return copies;
    }

    private static boolean[] rules(InventoryHandler handler) {
        boolean[] rules = new boolean[handler.getSlots()];
        for (int i = 0; i < rules.length; i++) {
            rules[i] = handler.isSlotAccessible(i) && !handler.isInfinite(i)
                    && handler.getInventoryPartitioner().getPartBySlot(i) instanceof IInventoryPartHandler.Default
                    && !handler.getStackInSlot(i).isEmpty() && !handler.extractItem(i, 1, true).isEmpty();
        }
        return rules;
    }

    @Override
    public List<ItemStack> contents() {
        return contents.stream().map(ItemStack::copy).toList();
    }

    @Override
    public boolean withdrawable(int index) {
        return index >= 0 && index < withdrawable.length && withdrawable[index];
    }

    @Override
    public Object backing() {
        return handler;
    }

    @Override
    public int carrierInventorySlot() {
        return found.inventorySlot();
    }

    @Override
    public boolean unchanged(ServerPlayer player) {
        if (!found.same(BackpackDiscovery.first(player)) || !usable(found.stack())) return false;
        if (BackpackWrapper.fromStack(found.stack()) != wrapper || wrapper.getInventoryHandler() != handler) return false;
        if (handler.getSlots() != contents.size()) return false;
        for (int i = 0; i < contents.size(); i++) {
            if (!ItemStack.matches(handler.getStackInSlot(i), contents.get(i))) return false;
        }
        return java.util.Arrays.equals(rules(handler), withdrawable);
    }

    @Override
    public void withdraw(Map<Integer, ItemStack> remaining) {
        handler.setSlotStacks(Map.copyOf(remaining), java.util.Set.copyOf(remaining.keySet()));
    }
}
