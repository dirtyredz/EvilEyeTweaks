package io.github.dirtyredz.evileyetweaks.inventory.furnace;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The routing decision table from the Fuel Goes Here 1.2.0 contract. */
class ForcedFuelPolicyTest {
    private static boolean decide(boolean enabled, boolean fuel, boolean forced, boolean empty, boolean same, int count, int max) {
        return ForcedFuelPolicy.suppressSmelting(enabled, fuel, forced, empty, same, count, max);
    }

    @Test
    void taggedFuelIntoEmptyFuelSlotSuppressesSmelting() {
        assertTrue(decide(true, true, true, true, false, 0, 64));
    }

    @Test
    void sameItemWithRoomSuppressesSmelting() {
        assertTrue(decide(true, true, true, false, true, 1, 64));
        assertTrue(decide(true, true, true, false, true, 63, 64));
    }

    @Test
    void fullFuelSlotKeepsNormalRouting() {
        assertFalse(decide(true, true, true, false, true, 64, 64));
        assertFalse(decide(true, true, true, false, true, 1, 1));
    }

    @Test
    void differentItemInFuelSlotKeepsNormalRouting() {
        assertFalse(decide(true, true, true, false, false, 1, 64));
    }

    @Test
    void untaggedFuelKeepsNormalRouting() {
        // Logs: fuel and smeltable, but not forced.
        assertFalse(decide(true, true, false, true, false, 0, 64));
    }

    @Test
    void nonFuelNeverSuppresses() {
        // A tagged item the menu does not see as fuel (e.g. a data pack tagged a non-fuel by mistake).
        assertFalse(decide(true, false, true, true, false, 0, 64));
        assertFalse(decide(true, false, false, true, false, 0, 64));
    }

    @Test
    void disabledFeatureKeepsVanillaRouting() {
        assertFalse(decide(false, true, true, true, false, 0, 64));
        assertFalse(decide(false, true, true, false, true, 1, 64));
    }

    @Test
    void sameItemComparisonIgnoresComponents() {
        // The caller reports item identity only, so a renamed coal stack still counts as "same item"; the
        // menu's merge then refuses it and nothing moves.
        assertTrue(decide(true, true, true, false, true, 10, 64));
    }
}
