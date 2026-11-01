package io.github.dirtyredz.evileyetweaks.inventory.furnace;

/**
 * Decides whether a shift-clicked stack should skip the furnace's "can this be smelted?" preference so
 * the menu's own routing sends it to the fuel slot instead. Pure: callers supply every fact.
 *
 * <p>The fuel-slot comparison is by item only (no components), matching the Fuel Goes Here 1.2.0
 * contract. The menu's normal slot merge still applies component rules, so a component-incompatible
 * stack simply fails to move; it is never lost.
 */
public final class ForcedFuelPolicy {
    private ForcedFuelPolicy() {
    }

    /**
     * @param enabled           the feature switch
     * @param fuel              the menu recognizes the incoming stack as fuel
     * @param forced            the incoming stack is in the forced-fuel tag
     * @param fuelSlotEmpty     the fuel slot is empty
     * @param fuelSlotSameItem  the fuel slot holds the same item as the incoming stack
     * @param fuelSlotCount     the fuel slot's stack count
     * @param fuelSlotMaxStack  the fuel slot stack's maximum stack size
     * @return {@code true} when the smelting preference must be suppressed
     */
    public static boolean suppressSmelting(boolean enabled, boolean fuel, boolean forced, boolean fuelSlotEmpty,
                                           boolean fuelSlotSameItem, int fuelSlotCount, int fuelSlotMaxStack) {
        if (!enabled || !fuel || !forced) {
            return false;
        }
        if (fuelSlotEmpty) {
            return true;
        }
        return fuelSlotSameItem && fuelSlotCount < fuelSlotMaxStack;
    }
}
