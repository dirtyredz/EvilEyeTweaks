package io.github.dirtyredz.evileyetweaks.integration.curios;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.ICuriosMenu;

import java.util.List;

/**
 * The equipment menu with both live curio layers. Implements {@link ICuriosMenu} so Curios's own slot-change
 * handling reaches it: {@link #resetSlots()} invalidates the session only when the handler topology really differs
 * from the opening (the server then closes it through the normal lifecycle, returning crafting items, and opens a
 * fresh panel) instead of renumbering slots under an open screen. The server also compares the handler topology
 * before every click and broadcast.
 */
public final class CuriosEquipmentMenu extends EquipmentMenu implements ICuriosMenu {
    private List<CuriosEquipmentSlots.Shape> openedWith;

    private CuriosEquipmentMenu(int containerId, Inventory inventory, EquipmentMenuData data, Container cosmetic, boolean writable) {
        super(containerId, inventory, data, cosmetic, writable);
        openedWith = CuriosEquipmentSlots.fingerprint(inventory.player);
    }

    static EquipmentMenu create(int containerId, Inventory inventory, EquipmentMenuData data, Container cosmetic, boolean writable) {
        return new CuriosEquipmentMenu(containerId, inventory, data, cosmetic, writable);
    }

    @Override
    protected void addCurioSlots() {
        for (CurioSlotId id : curios()) {
            addSlot(CuriosEquipmentSlots.create(player, id));
        }
    }

    @Override
    protected boolean topologyCurrent() {
        return openedWith == null || openedWith.equals(CuriosEquipmentSlots.fingerprint(player));
    }

    @Override
    public void resetSlots() {
        slotsReset();
    }

    @Override
    protected boolean handleCreativeClone(Slot slot, ClickType clickType, Player player) {
        if (clickType != ClickType.CLONE || !player.hasInfiniteMaterials() || !getCarried().isEmpty()
                || !CuriosEquipmentSlots.isCurioSlot(slot)) {
            return false;
        }
        ItemStack clone = CuriosEquipmentSlots.cloneStack(slot);
        if (!clone.isEmpty()) {
            setCarried(clone.copyWithCount(clone.getMaxStackSize()));
        }
        return true;
    }

    @Override
    protected void setCurioRender(String identifier, int index, boolean render) {
        for (CurioSlotId id : curios()) {
            if (!id.cosmetic() && id.identifier().equals(identifier) && id.index() == index) {
                CuriosEquipmentSlots.setRender(player, identifier, index, render);
                return;
            }
        }
    }

    @Override
    protected void describeCurio(Slot slot, CompoundTag entry) {
        CuriosEquipmentSlots.describe(slot, entry);
    }
}
