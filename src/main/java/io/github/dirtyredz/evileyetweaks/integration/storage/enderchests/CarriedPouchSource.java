package io.github.dirtyredz.evileyetweaks.integration.storage.enderchests;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The carried Ender Pouch as a withdrawal-only recipe ingredient source: the player's own vanilla ender inventory (the
 * backing {@code EnderStorageMenu} and the native pouch screen show), reached only while a permitted Pouch is worn or
 * in the main inventory. Never a Bag (shared owner/code storage), so no fill reaches another player's items; no menu is
 * built. The ender inventory is a plain container: a withdrawal is a slot write and nothing else.
 */
final class CarriedPouchSource implements CarriedIngredientSource {
    private final EnderSourceResolver.EnderSource source;
    private final List<ItemStack> contents;

    private CarriedPouchSource(EnderSourceResolver.EnderSource source) {
        this.source = source;
        this.contents = copy(source.backing(), source.capacity());
    }

    static CarriedIngredientSource bind(ServerPlayer player) {
        return EnderSourceResolver.select(player, true).map(selected -> new CarriedPouchSource(selected.source())).orElse(null);
    }

    private static List<ItemStack> copy(Container backing, int capacity) {
        List<ItemStack> copies = new ArrayList<>();
        for (int i = 0; i < capacity; i++) copies.add(backing.getItem(i).copy());
        return copies;
    }

    @Override
    public List<ItemStack> contents() {
        return contents.stream().map(ItemStack::copy).toList();
    }

    @Override
    public boolean withdrawable(int index) {
        return index >= 0 && index < contents.size() && !contents.get(index).isEmpty();
    }

    @Override
    public Object backing() {
        return source.backing();
    }

    @Override
    public int carrierInventorySlot() {
        return source.lockedInventorySlot();
    }

    @Override
    public boolean unchanged(ServerPlayer player) {
        if (!source.valid(player) || source.backing().getContainerSize() != source.capacity()) return false;
        for (int i = 0; i < contents.size(); i++) {
            if (!ItemStack.matches(source.backing().getItem(i), contents.get(i))) return false;
        }
        return true;
    }

    @Override
    public void withdraw(Map<Integer, ItemStack> remaining) {
        remaining.forEach((index, stack) -> source.backing().setItem(index, stack.copy()));
        source.backing().setChanged();
    }
}
