package io.github.dirtyredz.evileyetweaks.inventory.furnace;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

/**
 * Adapts a real furnace menu's stacks to {@link ForcedFuelPolicy}. It only answers the menu's
 * {@code canSmelt} question; the menu itself moves the items, fires slot callbacks and returns results.
 */
public final class FurnaceRoutingHooks {
    /** Kept in the removed mod's namespace so existing pack data extending this tag keeps working. */
    public static final TagKey<Item> FORCED_FUELS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("fuelgoeshere", "forced_fuels"));

    private FurnaceRoutingHooks() {
    }

    /**
     * @param incoming      the stack being shift-clicked from the player inventory
     * @param fuel          whether the menu treats {@code incoming} as fuel
     * @param fuelSlot      the menu's current fuel-slot stack
     * @param originalSmelt the menu's own {@code canSmelt} answer, evaluated only when needed
     * @return the smelting preference the menu should use
     */
    public static boolean canSmelt(net.minecraft.world.level.Level level, ItemStack incoming, boolean fuel, ItemStack fuelSlot, BooleanSupplier originalSmelt) {
        boolean suppress = ForcedFuelPolicy.suppressSmelting(
                io.github.dirtyredz.evileyetweaks.config.EffectiveTweaksSettings.forceFuel(level),
                fuel,
                fuel && incoming.is(FORCED_FUELS),
                fuelSlot.isEmpty(),
                !fuelSlot.isEmpty() && fuelSlot.getItem() == incoming.getItem(),
                fuelSlot.getCount(),
                fuelSlot.getMaxStackSize());
        return !suppress && originalSmelt.getAsBoolean();
    }
}
