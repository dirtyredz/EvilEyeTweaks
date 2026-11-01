package io.github.dirtyredz.evileyetweaks.entity.pets;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who owns a mob, and whether it should follow that owner around (Companion's follow rules). */
public final class PetOwnership {
    /** Per mob class: does it have a follow-owner goal? Decided by the first instance seen, as upstream. */
    private static final Map<Class<?>, Boolean> FOLLOWS_OWNER = new ConcurrentHashMap<>();

    private PetOwnership() {
    }

    @Nullable
    public static UUID ownerId(Mob mob) {
        return mob instanceof OwnableEntity ownable ? ownable.getOwnerUUID() : null;
    }

    /** The online owning player, wherever they are. */
    @Nullable
    public static ServerPlayer onlineOwner(Mob mob) {
        UUID id = ownerId(mob);
        return id != null && mob.level() instanceof ServerLevel level ? level.getServer().getPlayerList().getPlayer(id) : null;
    }

    /**
     * Whether {@code mob} should be brought to {@code owner}: the owner is alive and not spectating; the
     * mob is not leashed, not riding, not restricted away from the owner, not told to sit; horses only
     * when configured; other ownable mobs only if they have a follow-owner goal.
     */
    public static boolean shouldFollow(@Nullable LivingEntity owner, Mob mob, PetSettings settings) {
        if (owner == null || owner.isDeadOrDying() || owner.isSpectator() || mob.isLeashed() || mob.isPassenger()) {
            return false;
        }
        if (mob.hasRestriction() && !mob.isWithinRestriction(owner.blockPosition())) {
            return false;
        }
        if (mob instanceof TamableAnimal tamable) {
            return !tamable.isOrderedToSit();
        }
        if (mob instanceof AbstractHorse) {
            return settings.alwaysTeleportHorses();
        }
        return FOLLOWS_OWNER.computeIfAbsent(mob.getClass(), type -> mob.goalSelector.getAvailableGoals().stream()
                .map(WrappedGoal::getGoal).anyMatch(goal -> goal instanceof FollowOwnerGoal));
    }
}
