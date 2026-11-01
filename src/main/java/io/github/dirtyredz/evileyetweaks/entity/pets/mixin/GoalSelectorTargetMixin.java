package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.dirtyredz.evileyetweaks.entity.pets.InjuredPets;
import io.github.dirtyredz.evileyetweaks.entity.pets.PetTargetGoal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An injured pet starts no target goal. Wrapped at the selector because target goals override
 * {@code canUse}; the check costs one {@code instanceof} for every other goal.
 */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorTargetMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/goal/WrappedGoal;canUse()Z"))
    private boolean evileye_tweaks$injuredStartsNothing(WrappedGoal goal, Operation<Boolean> original) {
        if (goal.getGoal() instanceof PetTargetGoal target && target.evileye_tweaks$mob() instanceof TamableAnimal pet
                && !InjuredPets.wantsToAttack(pet, null)) {
            return false;
        }
        return original.call(goal);
    }
}
