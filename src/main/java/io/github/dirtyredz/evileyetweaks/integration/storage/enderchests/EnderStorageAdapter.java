package io.github.dirtyredz.evileyetweaks.integration.storage.enderchests;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import shetiphian.enderchests.common.item.IOpenable;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * EnderChests for the Ender tab and the recipe fill. Every EnderChests type lives in this package; callers reach it only
 * through {@code StorageIntegrations} after the loader check. Discovery, access checks and binding are in
 * {@link EnderSourceResolver}: the tab opens the selected Pouch or Bag (Pouch first), the recipe fill reads only a Pouch.
 */
public final class EnderStorageAdapter {
    private EnderStorageAdapter() {
    }

    public static boolean isEnderStorage(ItemStack stack) {
        return stack.getItem() instanceof IOpenable;
    }

    /** The opening of the selected pouch or bag, or null when the player carries no usable one. */
    public static BooleanSupplier prepare(ServerPlayer player) {
        Optional<EnderSourceResolver.Selected> selected = EnderSourceResolver.select(player, false);
        if (selected.isEmpty()) {
            return null;
        }
        EnderSourceResolver.EnderSource source = selected.get().source();
        ItemStack stack = selected.get().stack();
        return () -> EquipmentStorageMenus.openEnder(player, source, stack.getHoverName());
    }

    /** The carried Ender Pouch as a withdrawal-only recipe ingredient source, or null; never a Bag. */
    public static CarriedIngredientSource pouchIngredients(ServerPlayer player) {
        return CarriedPouchSource.bind(player);
    }
}
