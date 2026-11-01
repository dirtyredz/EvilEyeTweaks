package io.github.dirtyredz.evileyetweaks.entity.despawn.mixin;

import io.github.dirtyredz.evileyetweaks.entity.despawn.DespawnRecord;
import io.github.dirtyredz.evileyetweaks.entity.despawn.DespawnState;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mob seams for the despawn rules: the pick-up persistence write, persistence requests, the far-away and
 * idle discards in {@code checkDespawn} (not the peaceful one), and saving the bookkeeping.
 */
@Mixin(Mob.class)
public abstract class MobDespawnMixin implements DespawnState {
    @Shadow
    private boolean persistenceRequired;

    @Unique
    private final DespawnRecord evileye_tweaks$despawn = new DespawnRecord();
    @Unique
    private boolean evileye_tweaks$persistentBeforeEquip;

    @Override
    public DespawnRecord evileye_tweaks$despawn() {
        return evileye_tweaks$despawn;
    }

    @Override
    public void evileye_tweaks$forcePersistence(boolean persistent) {
        persistenceRequired = persistent;
    }

    @Inject(method = "setItemSlotAndDropWhenKilled", at = @At("HEAD"))
    private void evileye_tweaks$beforeEquip(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        evileye_tweaks$persistentBeforeEquip = persistenceRequired;
    }

    @Inject(method = "setItemSlotAndDropWhenKilled", at = @At("TAIL"))
    private void evileye_tweaks$afterEquip(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        MobDespawnHooks.onItemEquipped((Mob) (Object) this, slot, evileye_tweaks$persistentBeforeEquip);
    }

    @Inject(method = "setPersistenceRequired", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$guardPersistence(CallbackInfo ci) {
        if (MobDespawnHooks.ignorePersistenceRequest((Mob) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "checkDespawn", cancellable = true,
            at = {@At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;discard()V", ordinal = 1),
                    @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;discard()V", ordinal = 2)})
    private void evileye_tweaks$beforeDespawn(CallbackInfo ci) {
        if (MobDespawnHooks.keepOnDespawn((Mob) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void evileye_tweaks$save(CompoundTag tag, CallbackInfo ci) {
        evileye_tweaks$despawn.save(tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void evileye_tweaks$load(CompoundTag tag, CallbackInfo ci) {
        evileye_tweaks$despawn.load(tag);
    }
}
