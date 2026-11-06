package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.HandlerShape;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.Region;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The equipment menu index contract: fixed ranges, then curios in upstream order. */
class EquipmentSlotLayoutTest {
    private static final List<CurioSlotId> CURIOS = EquipmentSlotLayout.curioSlots(List.of(
            new HandlerShape("ring", 2, true),
            new HandlerShape("charm", 1, false)));

    @Test
    void fixedRanges() {
        assertEquals(0, EquipmentSlotLayout.RESULT);
        assertEquals(1, EquipmentSlotLayout.CRAFT_START);
        assertEquals(5, EquipmentSlotLayout.CRAFT_END);
        assertEquals(5, EquipmentSlotLayout.ARMOR_START);
        assertEquals(9, EquipmentSlotLayout.ARMOR_END);
        assertEquals(9, EquipmentSlotLayout.INVENTORY_START);
        assertEquals(36, EquipmentSlotLayout.INVENTORY_END);
        assertEquals(36, EquipmentSlotLayout.HOTBAR_START);
        assertEquals(45, EquipmentSlotLayout.HOTBAR_END);
        assertEquals(45, EquipmentSlotLayout.OFFHAND);
        assertEquals(46, EquipmentSlotLayout.COSMETIC_START);
        assertEquals(50, EquipmentSlotLayout.COSMETIC_END);
        assertEquals(50, EquipmentSlotLayout.CURIO_START);
    }

    @Test
    void curioSlotsAreFunctionalThenCosmeticPerIndexInUpstreamOrder() {
        assertEquals(List.of(
                new CurioSlotId("ring", 0, false),
                new CurioSlotId("ring", 0, true),
                new CurioSlotId("ring", 1, false),
                new CurioSlotId("ring", 1, true),
                new CurioSlotId("charm", 0, false)), CURIOS);
    }

    @Test
    void typesWithoutCosmeticsOmitThem() {
        List<CurioSlotId> slots = EquipmentSlotLayout.curioSlots(List.of(new HandlerShape("charm", 3, false)));
        assertEquals(3, slots.size());
        assertTrue(slots.stream().noneMatch(CurioSlotId::cosmetic));
    }

    @Test
    void unknownIdentifiersAreNeverSkipped() {
        List<CurioSlotId> slots = EquipmentSlotLayout.curioSlots(List.of(new HandlerShape("some_mod:odd/thing", 1, true)));
        assertEquals(2, slots.size());
        assertEquals("some_mod:odd/thing", slots.get(0).identifier());
    }

    @Test
    void noHandlersMeansNoCurios() {
        assertTrue(EquipmentSlotLayout.curioSlots(List.of()).isEmpty());
    }

    @Test
    void zeroSlotTypesContributeNothing() {
        assertTrue(EquipmentSlotLayout.curioSlots(List.of(new HandlerShape("ring", 0, true))).isEmpty());
    }

    @Test
    void curioSlotsAreDeterministic() {
        List<HandlerShape> shapes = List.of(new HandlerShape("a", 2, true), new HandlerShape("b", 3, false));
        assertEquals(EquipmentSlotLayout.curioSlots(shapes), EquipmentSlotLayout.curioSlots(shapes));
    }

    @Test
    void regionOfFixedBoundaries() {
        assertEquals(Region.RESULT, EquipmentSlotLayout.regionOf(0, CURIOS));
        assertEquals(Region.CRAFTING, EquipmentSlotLayout.regionOf(1, CURIOS));
        assertEquals(Region.CRAFTING, EquipmentSlotLayout.regionOf(4, CURIOS));
        assertEquals(Region.ARMOR, EquipmentSlotLayout.regionOf(5, CURIOS));
        assertEquals(Region.ARMOR, EquipmentSlotLayout.regionOf(8, CURIOS));
        assertEquals(Region.INVENTORY, EquipmentSlotLayout.regionOf(9, CURIOS));
        assertEquals(Region.INVENTORY, EquipmentSlotLayout.regionOf(35, CURIOS));
        assertEquals(Region.HOTBAR, EquipmentSlotLayout.regionOf(36, CURIOS));
        assertEquals(Region.HOTBAR, EquipmentSlotLayout.regionOf(44, CURIOS));
        assertEquals(Region.OFFHAND, EquipmentSlotLayout.regionOf(45, CURIOS));
        assertEquals(Region.COSMETIC_ARMOR, EquipmentSlotLayout.regionOf(46, CURIOS));
        assertEquals(Region.COSMETIC_ARMOR, EquipmentSlotLayout.regionOf(49, CURIOS));
    }

    @Test
    void regionOfCuriosDistinguishesFunctionalFromCosmetic() {
        assertEquals(Region.CURIO, EquipmentSlotLayout.regionOf(50, CURIOS));
        assertEquals(Region.COSMETIC_CURIO, EquipmentSlotLayout.regionOf(51, CURIOS));
        assertEquals(Region.CURIO, EquipmentSlotLayout.regionOf(52, CURIOS));
        assertEquals(Region.COSMETIC_CURIO, EquipmentSlotLayout.regionOf(53, CURIOS));
        assertEquals(Region.CURIO, EquipmentSlotLayout.regionOf(54, CURIOS));
    }

    @Test
    void regionOfPastTheEndThrows() {
        assertThrows(IndexOutOfBoundsException.class, () -> EquipmentSlotLayout.regionOf(55, CURIOS));
        assertThrows(IndexOutOfBoundsException.class, () -> EquipmentSlotLayout.regionOf(50, List.of()));
    }

    @Test
    void armorInventorySlotRunsHeadToFeet() {
        assertEquals(39, EquipmentSlotLayout.armorInventorySlot(0));
        assertEquals(38, EquipmentSlotLayout.armorInventorySlot(1));
        assertEquals(37, EquipmentSlotLayout.armorInventorySlot(2));
        assertEquals(36, EquipmentSlotLayout.armorInventorySlot(3));
    }

    @Test
    void armorIndexMapsHeadToFeetOntoMenuSlots() {
        assertEquals(5, EquipmentSlotLayout.armorIndex(0));
        assertEquals(8, EquipmentSlotLayout.armorIndex(3));
    }

    @Test
    void cosmeticStorageRunsHeadToFeetMenuOntoFeetToHeadStorage() {
        assertEquals(3, EquipmentSlotLayout.cosmeticStorage(46));
        assertEquals(2, EquipmentSlotLayout.cosmeticStorage(47));
        assertEquals(1, EquipmentSlotLayout.cosmeticStorage(48));
        assertEquals(0, EquipmentSlotLayout.cosmeticStorage(49));
    }
}
