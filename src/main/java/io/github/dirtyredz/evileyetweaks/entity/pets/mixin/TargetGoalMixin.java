package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import io.github.dirtyredz.evileyetweaks.entity.pets.InjuredPets;
import io.github.dirtyredz.evileyetweaks.entity.pets.PetTargetGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An injured pet drops a fight it should not continue; exposes the goal's mob to the selector seam. */
@Mixin(TargetGoal.class)
public abstract class TargetGoalMixin implements PetTargetGoal {
    @Shadow
    @Final
    protected Mob mob;
    @Shadow
    protected LivingEntity targetMob;

    @Override
    public Mob evileye_tweaks$mob() {
        return mob;
    }

    @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$injuredStops(CallbackInfoReturnable<Boolean> cir) {
        if (targetMob != null && mob instanceof TamableAnimal pet && !InjuredPets.wantsToAttack(pet, targetMob)) {
            cir.setReturnValue(false);
        }
    }
}
