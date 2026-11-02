package io.github.dirtyredz.evileyetweaks.inventory.refill;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.HashSet;
import java.util.Set;

/** Immutable full-component facts for the pure refill policy. Never retains a live stack. */
public final class RefillStacks {
    private RefillStacks() { }

    public static boolean loyalty(ItemStack stack) {
        return stack.getEnchantments().keySet().stream().anyMatch(holder -> holder.is(Enchantments.LOYALTY));
    }

    public static RefillPolicy.Candidate<InventoryStackKey> candidate(int index, ItemStack stack) {
        Set<String> kinds = new HashSet<>();
        if (stack.is(ItemTags.PICKAXES)) kinds.add("pickaxe");
        if (stack.is(ItemTags.AXES)) kinds.add("axe");
        if (stack.is(ItemTags.SHOVELS)) kinds.add("shovel");
        if (stack.is(ItemTags.HOES)) kinds.add("hoe");
        if (stack.is(ItemTags.SWORDS)) kinds.add("sword");
        // Tier attack bonus is monotonic across vanilla mining tiers (wood/gold share tier zero).
        // Modded TieredItems publish the same API; non-tiered items tie and rank by remaining durability.
        int tier = stack.getItem() instanceof TieredItem tool
                ? Math.round(tool.getTier().getAttackDamageBonus() * 100) : 0;
        return new RefillPolicy.Candidate<>(index, InventoryStackKey.of(stack, false), InventoryStackKey.of(stack, true), kinds, tier,
                stack.isDamageableItem() ? Math.max(0, stack.getMaxDamage() - stack.getDamageValue()) : 0,
                stack.getCount(), loyalty(stack));
    }
}
