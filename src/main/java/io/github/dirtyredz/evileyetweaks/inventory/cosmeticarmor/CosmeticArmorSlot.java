package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * A cosmetic armour position. Placement accepts one item that could be worn there (CAR's rule); taking out is always
 * allowed, so migrated nonstandard stacks (a hat placed by command, a stack of two) can still be removed. No equip
 * callbacks fire: the stack is appearance only.
 */
public final class CosmeticArmorSlot extends Slot {
    private static final Map<EquipmentSlot, ResourceLocation> EMPTY_ICONS = Map.of(
            EquipmentSlot.FEET, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            EquipmentSlot.LEGS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            EquipmentSlot.CHEST, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            EquipmentSlot.HEAD, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET);

    private final Player player;
    private final EquipmentSlot equipmentSlot;
    private final boolean writable;

    /**
     * @param storageSlot index in the cosmetic container (0 feet .. 3 head)
     * @param writable    false when the stored document is unreadable: nothing may be placed
     */
    public CosmeticArmorSlot(Container container, int storageSlot, Player player, boolean writable) {
        super(container, storageSlot, 0, 0);
        this.player = player;
        this.equipmentSlot = CosmeticArmorInventory.STORAGE_SLOTS[storageSlot];
        this.writable = writable;
    }

    public EquipmentSlot equipmentSlot() {
        return equipmentSlot;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return writable && stack.canEquip(equipmentSlot, player);
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_ICONS.get(equipmentSlot));
    }
}
