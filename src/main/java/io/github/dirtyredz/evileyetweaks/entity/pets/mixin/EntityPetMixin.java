package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.pets.PetTravel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Two entity rules for owned pets: they only use a portal on their own when the owner stands close by
 * (they travel with the owner through {@code PetTravel} instead), and a player's sweeping attacks treat
 * the player's own pets as allies.
 */
@Mixin(Entity.class)
public abstract class EntityPetMixin {
    @Inject(method = "canChangeDimensions", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$onlyWithOwnerNearby(Level from, Level to, CallbackInfoReturnable<Boolean> cir) {
        double radius = io.github.dirtyredz.evileyetweaks.config.EffectiveTweaksSettings.ownerRadius(from);
        if (radius < 0 || PetTravel.isTraveling() || !(this instanceof OwnableEntity ownable)) {
            return;
        }
        UUID ownerId = ownable.getOwnerUUID();
        if (ownerId == null) {
            return;
        }
        Entity self = (Entity) (Object) this;
        Player owner = self.level().getPlayerByUUID(ownerId);
        if (owner == null || owner.distanceToSqr(self) > radius * radius) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$sparePets(Entity other, CallbackInfoReturnable<Boolean> cir) {
        PetSettings settings = TweaksConfig.pets();
        if (io.github.dirtyredz.evileyetweaks.config.EffectiveTweaksSettings.sweep(((Entity)(Object)this).level()) && (Object) this instanceof Player player && other instanceof OwnableEntity ownable
                && player.getUUID().equals(ownable.getOwnerUUID())) {
            cir.setReturnValue(true);
        }
    }
}
