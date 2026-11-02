package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Death, cloning and logout. On death without keepInventory (and without {@code keepThroughDeath}) the cosmetic
 * stacks join the ordinary death drops at the highest priority, so grave and death-storage mods see them like any
 * other drop; Curse of Vanishing destroys them as it does worn armour. The document (receipt and skin flags included)
 * always moves to the respawned or returning player object: NeoForge copies only {@code PlayerPersisted} itself.
 */
public final class CosmeticArmorLifecycle {
    private CosmeticArmorLifecycle() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingDropsEvent.class, CosmeticArmorLifecycle::onDrops);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, CosmeticArmorLifecycle::onClone);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, CosmeticArmorSync::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, CosmeticArmorSync::onRespawn);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, CosmeticArmorSync::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.StartTracking.class, CosmeticArmorSync::onStartTracking);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, CosmeticArmorLifecycle::onLoggedOut);
    }

    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)
                || TweaksConfig.cosmeticArmor().keepThroughDeath()) {
            return;
        }
        CosmeticArmorInventory inventory = CosmeticArmorInventory.of(player);
        if (!inventory.readable()) {
            return;
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (stack.isEmpty() || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                continue;
            }
            event.getDrops().add(dropAround(player, stack));
        }
        inventory.setChanged();
    }

    /** An item entity thrown around the player the way a death drop is ({@code Player.drop(stack, true, false)}). */
    private static ItemEntity dropAround(ServerPlayer player, ItemStack stack) {
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), stack);
        entity.setPickUpDelay(40);
        float speed = player.getRandom().nextFloat() * 0.5F;
        float angle = player.getRandom().nextFloat() * (float) (Math.PI * 2);
        entity.setDeltaMovement(-Mth.sin(angle) * speed, 0.2F, Mth.cos(angle) * speed);
        return entity;
    }

    static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer fresh) || !(event.getOriginal() instanceof ServerPlayer original)) {
            return;
        }
        CompoundTag old = original.getPersistentData();
        if (old.contains(CosmeticArmorData.KEY)) {
            fresh.getPersistentData().put(CosmeticArmorData.KEY, old.get(CosmeticArmorData.KEY).copy());
        }
        CosmeticArmorInventory.forget(fresh);
        CosmeticArmorInventory.forget(original);
    }

    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        CosmeticArmorSync.onLoggedOut(event);
        if (event.getEntity() instanceof ServerPlayer player) {
            CosmeticArmorInventory.forget(player);
        }
    }
}
