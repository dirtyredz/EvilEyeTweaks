package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Map;

/** A real armour slot with the player inventory menu's rules (vanilla's {@code ArmorSlot} is package-private). */
public final class EquipmentArmorSlot extends Slot {
    private static final Map<EquipmentSlot, ResourceLocation> EMPTY_ICONS = Map.of(
            EquipmentSlot.FEET, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            EquipmentSlot.LEGS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            EquipmentSlot.CHEST, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            EquipmentSlot.HEAD, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET);

    private final Player owner;
    private final EquipmentSlot equipmentSlot;

    public EquipmentArmorSlot(Container inventory, Player owner, EquipmentSlot equipmentSlot, int inventorySlot) {
        super(inventory, inventorySlot, 0, 0);
        this.owner = owner;
        this.equipmentSlot = equipmentSlot;
    }

    public EquipmentSlot equipmentSlot() {
        return equipmentSlot;
    }

    @Override
    public void setByPlayer(ItemStack stack, ItemStack previous) {
        owner.onEquipItem(equipmentSlot, previous, stack);
        super.setByPlayer(stack, previous);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.canEquip(equipmentSlot, owner);
    }

    @Override
    public boolean mayPickup(Player player) {
        ItemStack stack = getItem();
        return !stack.isEmpty() && !player.isCreative() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)
                ? false : super.mayPickup(player);
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_ICONS.get(equipmentSlot));
    }
}
