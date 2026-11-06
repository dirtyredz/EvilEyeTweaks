package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.Region;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentTransferPolicy.Fit;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentTransferPolicy.Range;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Shift-click destinations: real equipment first, cosmetic slots never automatic. */
class EquipmentTransferPolicyTest {
    private static final Range ALL_FORWARD = new Range(9, 45, false);

    @Test
    void resultFillsInventoryAndHotbarFromTheEnd() {
        assertEquals(List.of(new Range(9, 45, true)), EquipmentTransferPolicy.destinations(Region.RESULT, Fit.NONE));
    }

    @Test
    void everyOtherSourceReturnsToTheInventoryForward() {
        for (Region region : List.of(Region.CRAFTING, Region.ARMOR, Region.OFFHAND, Region.COSMETIC_ARMOR,
                Region.CURIO, Region.COSMETIC_CURIO)) {
            assertEquals(List.of(ALL_FORWARD), EquipmentTransferPolicy.destinations(region, Fit.NONE), region.name());
        }
    }

    @Test
    void fitIsIgnoredWhenMovingOutOfEquipment() {
        Fit fit = new Fit(6, true, List.of(50));
        assertEquals(List.of(ALL_FORWARD), EquipmentTransferPolicy.destinations(Region.CURIO, fit));
    }

    @Test
    void inventoryTriesArmorThenCuriosThenHotbar() {
        Fit fit = new Fit(6, false, List.of(50, 52));
        assertEquals(List.of(new Range(6, 7, false), new Range(50, 51, false), new Range(52, 53, false),
                new Range(36, 45, false)), EquipmentTransferPolicy.destinations(Region.INVENTORY, fit));
    }

    @Test
    void hotbarWithNoFitSwapsIntoTheInventory() {
        assertEquals(List.of(new Range(9, 36, false)), EquipmentTransferPolicy.destinations(Region.HOTBAR, Fit.NONE));
    }

    @Test
    void inventoryWithNoFitMovesToTheHotbar() {
        assertEquals(List.of(new Range(36, 45, false)), EquipmentTransferPolicy.destinations(Region.INVENTORY, Fit.NONE));
    }

    @Test
    void offhandFitComesAfterArmor() {
        Fit fit = new Fit(5, true, List.of());
        assertEquals(List.of(new Range(5, 6, false), new Range(45, 46, false), new Range(36, 45, false)),
                EquipmentTransferPolicy.destinations(Region.INVENTORY, fit));
    }

    @Test
    void cosmeticSlotsAreNeverAutomaticDestinations() {
        Fit fit = new Fit(8, true, List.of(50, 52));
        for (Region source : Region.values()) {
            for (Range range : EquipmentTransferPolicy.destinations(source, fit)) {
                for (int index = range.start(); index < range.end(); index++) {
                    assertTrue(index < 46 || fit.curioIndices().contains(index),
                            source + " must not target index " + index);
                }
            }
        }
    }
}
