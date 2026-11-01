package io.github.dirtyredz.evileyetweaks.entity.despawn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Armour a dispenser puts on a mob counts as picked up: it no longer makes the mob persistent by itself. */
@Mixin(ArmorItem.class)
public abstract class ArmorDispenseMixin {
    @WrapOperation(method = "dispenseArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;setPersistenceRequired()V"))
    private static void evileye_tweaks$asPickup(Mob mob, Operation<Void> original, @Local EquipmentSlot slot) {
        boolean wasPersistent = mob.isPersistenceRequired();
        original.call(mob);
        MobDespawnHooks.onItemEquipped(mob, slot, wasPersistent);
    }
}
