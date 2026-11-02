package io.github.dirtyredz.evileyetweaks.entity.slowfall.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.dirtyredz.evileyetweaks.entity.slowfall.SlowFalling;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Two wraps of vanilla's own {@code hasEffect(SLOW_FALLING)} checks, both limited to players and to calls
 * that ask about Slow Falling (other effect checks in the same methods pass through untouched).
 * Runs on both sides, so the local player's prediction uses the same rule as the server's fall tracking.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    /**
     * {@code aiStep}: vanilla resets the fall distance every tick while the effect is active. Report "no
     * effect" here so the distance accumulates (levitation keeps its own reset).
     */
    @WrapOperation(method = "aiStep",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean evileye_tweaks$keepFallDistance(LivingEntity self, Holder<MobEffect> effect, Operation<Boolean> original) {
        if (effect == MobEffects.SLOW_FALLING && SlowFalling.appliesTo(self)) {
            return false;
        }
        return original.call(self, effect);
    }

    /** {@code travel}: the reduced gravity only counts once the player has fallen past the threshold. */
    @WrapOperation(method = "travel",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean evileye_tweaks$floatAfterThreshold(LivingEntity self, Holder<MobEffect> effect, Operation<Boolean> original) {
        boolean has = original.call(self, effect);
        if (has && effect == MobEffects.SLOW_FALLING && SlowFalling.appliesTo(self)) {
            return SlowFalling.floating(self);
        }
        return has;
    }
}
