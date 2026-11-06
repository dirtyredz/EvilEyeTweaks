package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import java.util.ArrayList;
import java.util.List;

/**
 * The equipment menu's stable index contract. Pure.
 *
 * <pre>
 *  0       crafting result          9-35  main inventory       46-49  cosmetic armour, head to feet
 *  1-4     2x2 crafting inputs      36-44 hotbar               50+    curio slots: for each upstream type in order,
 *  5-8     real armour, head..feet  45    offhand                     each index: functional, then its cosmetic
 * </pre>
 *
 * Curio indices never move within one opening: the ordered identities travel in the opening data, and a topology
 * change closes the menu instead of renumbering it.
 */
public final class EquipmentSlotLayout {
    public static final int RESULT = 0;
    public static final int CRAFT_START = 1;
    public static final int CRAFT_END = 5;
    public static final int ARMOR_START = 5;
    public static final int ARMOR_END = 9;
    public static final int INVENTORY_START = 9;
    public static final int INVENTORY_END = 36;
    public static final int HOTBAR_START = 36;
    public static final int HOTBAR_END = 45;
    public static final int OFFHAND = 45;
    public static final int COSMETIC_START = 46;
    public static final int COSMETIC_END = 50;
    public static final int CURIO_START = 50;
    /** Most curio slots one menu may carry (both layers); larger topologies are refused, never truncated. */
    public static final int MAX_CURIO_SLOTS = 512;

    /** What occupies a menu index. */
    public enum Region { RESULT, CRAFTING, ARMOR, INVENTORY, HOTBAR, OFFHAND, COSMETIC_ARMOR, CURIO, COSMETIC_CURIO }

    /** One curio slot identity: upstream type, index within it, and which layer. */
    public record CurioSlotId(String identifier, int index, boolean cosmetic) {
    }

    /** What the opening needs to know about one upstream slot type. */
    public record HandlerShape(String identifier, int slots, boolean hasCosmetic) {
    }

    private EquipmentSlotLayout() {
    }

    /** Ordered identities: per type in upstream order, per index, the functional slot then (if any) its cosmetic. */
    public static List<CurioSlotId> curioSlots(List<HandlerShape> handlers) {
        List<CurioSlotId> out = new ArrayList<>();
        for (HandlerShape handler : handlers) {
            for (int i = 0; i < handler.slots(); i++) {
                out.add(new CurioSlotId(handler.identifier(), i, false));
                if (handler.hasCosmetic()) {
                    out.add(new CurioSlotId(handler.identifier(), i, true));
                }
            }
        }
        return out;
    }

    public static Region regionOf(int index, List<CurioSlotId> curios) {
        if (index == RESULT) {
            return Region.RESULT;
        }
        if (index < CRAFT_END) {
            return Region.CRAFTING;
        }
        if (index < ARMOR_END) {
            return Region.ARMOR;
        }
        if (index < INVENTORY_END) {
            return Region.INVENTORY;
        }
        if (index < HOTBAR_END) {
            return Region.HOTBAR;
        }
        if (index == OFFHAND) {
            return Region.OFFHAND;
        }
        if (index < COSMETIC_END) {
            return Region.COSMETIC_ARMOR;
        }
        int curio = index - CURIO_START;
        if (curio < 0 || curio >= curios.size()) {
            throw new IndexOutOfBoundsException("menu index " + index);
        }
        return curios.get(curio).cosmetic() ? Region.COSMETIC_CURIO : Region.CURIO;
    }

    /** Menu index of the armour slot for an armour position (0 head .. 3 feet). */
    public static int armorIndex(int headToFeet) {
        return ARMOR_START + headToFeet;
    }

    /** Player-inventory slot backing armour position {@code headToFeet} (39 head .. 36 feet). */
    public static int armorInventorySlot(int headToFeet) {
        return 39 - headToFeet;
    }

    /** Cosmetic storage index (0 feet .. 3 head) of the cosmetic menu index {@code 46..49}. */
    public static int cosmeticStorage(int menuIndex) {
        return 3 - (menuIndex - COSMETIC_START);
    }
}
