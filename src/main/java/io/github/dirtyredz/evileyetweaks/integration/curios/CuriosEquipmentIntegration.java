package io.github.dirtyredz.evileyetweaks.integration.curios;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import java.util.List;

/**
 * The loader gate for the Curios-backed equipment menu. This class names no Curios type, in signatures or bodies, so
 * it loads safely without Curios; every Curios call sits behind {@link #loaded()} in {@link CuriosEquipmentSlots} and
 * {@link CuriosEquipmentMenu}.
 */
public final class CuriosEquipmentIntegration {
    public static final String MOD_ID = "curios";
    private static Boolean loaded;

    private CuriosEquipmentIntegration() {
    }

    public static boolean loaded() {
        Boolean value = loaded;
        if (value == null) {
            value = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
            loaded = value;
        }
        return value;
    }

    /** The ordered curio identities the equipment menu would show for {@code player} right now. */
    public static List<CurioSlotId> topology(Player player) {
        return CuriosEquipmentSlots.topology(player);
    }

    public static EquipmentMenu createMenu(int containerId, Inventory inventory, EquipmentMenuData data, Container cosmetic, boolean writable) {
        return CuriosEquipmentMenu.create(containerId, inventory, data, cosmetic, writable);
    }
}
