package io.github.dirtyredz.evileyetweaks.entity.pets;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Injured pets (Companion): at or below the configured share of health they stop fighting monsters and
 * start no new fights, and when hurt again they break off and move behind their owner (at most every
 * 30 seconds). There is no stored "injured" state; health is checked each time.
 */
public final class InjuredPets {
    private InjuredPets() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, InjuredPets::onDamaged);
    }

    public static boolean isInjured(LivingEntity pet) {
        return PetRules.isInjured(pet.getHealth(), pet.getMaxHealth(), TweaksConfig.pets().injuredHealthRatio());
    }

    /** Whether {@code pet} may (keep) attacking {@code target}; {@code null} asks whether it may start. */
    public static boolean wantsToAttack(TamableAnimal pet, @Nullable LivingEntity target) {
        if (!pet.isTame()) {
            return true;
        }
        boolean hostile = target instanceof Enemy || target instanceof IronGolem;
        return PetRules.wantsToAttack(TweaksConfig.pets(), isInjured(pet), target != null, hostile);
    }

    private static void onDamaged(LivingDamageEvent.Post event) {
        PetSettings settings = TweaksConfig.pets();
        if (settings.injuredTeleportToOwner() && event.getEntity() instanceof TamableAnimal pet && !pet.level().isClientSide
                && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            retreat(pet, event.getSource(), settings);
        }
    }

    static void retreat(TamableAnimal pet, DamageSource source, PetSettings settings) {
        if (!isInjured(pet)) {
            return;
        }
        LivingEntity owner = pet.getOwner();
        if (owner == null) {
            return;
        }
        stopAttacking(pet);
        if (source.getEntity() instanceof Mob attacker) {
            stopAttacking(attacker);
        }
        if (owner == source.getEntity() || !PetOwnership.shouldFollow(owner, pet, settings)) {
            return;
        }
        TamablePet tamable = (TamablePet) pet;
        long now = pet.level().getGameTime();
        if (!PetRules.injuredTeleportReady(tamable.evileye_tweaks$lastInjuredTeleport(), now)) {
            return;
        }
        tamable.evileye_tweaks$setLastInjuredTeleport(now);
        BlockPos behind = owner.blockPosition().relative(owner.getDirection().getOpposite(), 3);
        tamable.evileye_tweaks$teleportNear(behind);
    }

    static void stopAttacking(Mob mob) {
        mob.setTarget(null);
        mob.targetSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).forEach(WrappedGoal::stop);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }
}
