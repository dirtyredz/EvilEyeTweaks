package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.Region;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a shift-click sends a stack, as an ordered list of menu ranges to try. Pure.
 *
 * <ul>
 *   <li>Out of anything that is not the inventory (result, crafting, armour, offhand, cosmetic, curios): into the
 *       inventory and hotbar; the crafting result fills from the hotbar end, like vanilla.</li>
 *   <li>Out of the inventory or hotbar: real equipment first (the matching empty armour slot, the empty offhand for an
 *       offhand item, then functional curio slots that accept it), then the vanilla inventory/hotbar swap.</li>
 * </ul>
 *
 * Cosmetic slots are never an automatic destination: they fill only when the player puts an item there directly.
 */
public final class EquipmentTransferPolicy {
    /** One destination range, {@code [start, end)}, filled from the end when {@code reverse}. */
    public record Range(int start, int end, boolean reverse) {
        static Range of(int index) {
            return new Range(index, index + 1, false);
        }
    }

    /**
     * Facts about the moving stack.
     *
     * @param armorIndex     menu index of the empty armour slot it fits, or -1
     * @param offhandFits    it is an offhand item and the offhand is empty
     * @param curioIndices   menu indices of functional curio slots that are empty and accept it, in menu order
     */
    public record Fit(int armorIndex, boolean offhandFits, List<Integer> curioIndices) {
        public static final Fit NONE = new Fit(-1, false, List.of());
    }

    private EquipmentTransferPolicy() {
    }

    public static List<Range> destinations(Region source, Fit fit) {
        List<Range> out = new ArrayList<>();
        switch (source) {
            case RESULT -> out.add(new Range(EquipmentSlotLayout.INVENTORY_START, EquipmentSlotLayout.HOTBAR_END, true));
            case INVENTORY, HOTBAR -> {
                if (fit.armorIndex() >= 0) {
                    out.add(Range.of(fit.armorIndex()));
                }
                if (fit.offhandFits()) {
                    out.add(Range.of(EquipmentSlotLayout.OFFHAND));
                }
                for (int index : fit.curioIndices()) {
                    out.add(Range.of(index));
                }
                out.add(source == Region.INVENTORY
                        ? new Range(EquipmentSlotLayout.HOTBAR_START, EquipmentSlotLayout.HOTBAR_END, false)
                        : new Range(EquipmentSlotLayout.INVENTORY_START, EquipmentSlotLayout.INVENTORY_END, false));
            }
            default -> out.add(new Range(EquipmentSlotLayout.INVENTORY_START, EquipmentSlotLayout.HOTBAR_END, false));
        }
        return out;
    }
}
