package io.github.dirtyredz.evileyetweaks.entity.pets;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A safe landing spot for a pet near a target (Companion's teleport search): at most 25 random spots
 * within 3 blocks horizontally and 1 vertically, never right next to the target and never in front of
 * the owner; then, for walkers, one more round at ground level below the target. Bounded: at most
 * 50 candidate checks plus a 25-block downward probe. Works for a target in another dimension.
 */
public final class PetTeleportSearch {
    private static final int ATTEMPTS = 25;
    private static final int PROBE_DEPTH = 25;
    private static final double TOO_CLOSE_SQR = 16.0;

    private PetTeleportSearch() {
    }

    /**
     * @param allowOpen landing in open air: {@code null} = only for flying pets
     * @param owner     the owner to land behind or beside, or {@code null}
     */
    public static Optional<Vec3> find(Mob mob, ServerLevel level, BlockPos target, @Nullable Boolean allowOpen,
                                      @Nullable Entity owner) {
        boolean open = allowOpen != null ? allowOpen
                : mob instanceof FlyingAnimal || (mob instanceof TamablePet pet && pet.evileye_tweaks$canFlyToOwner());
        Optional<Vec3> spot = around(mob, level, target, open, owner);
        if (spot.isPresent() || open) {
            return spot;
        }
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, target);
        if (ground.getY() < target.getY()) {
            return around(mob, level, ground, false, owner);
        }
        BlockPos.MutableBlockPos probe = target.mutable();
        for (int i = 0; i < PROBE_DEPTH && probe.getY() > level.getMinBuildHeight(); i++) {
            probe.move(0, -1, 0);
            if (level.isLoaded(probe) && level.getBlockState(probe).blocksMotion()) {
                return around(mob, level, probe.immutable(), false, owner);
            }
        }
        return Optional.empty();
    }

    private static Optional<Vec3> around(Mob mob, ServerLevel level, BlockPos target, boolean open, @Nullable Entity owner) {
        if (mob.level() == level && mob.distanceToSqr(Vec3.atCenterOf(target)) < TOO_CLOSE_SQR) {
            return Optional.empty();
        }
        for (int i = 0; i < ATTEMPTS; i++) {
            int dx = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            int dz = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            int dy = mob.getRandom().nextIntBetweenInclusive(-1, 1);
            if (Math.abs(dx) + Math.abs(dz) < 2 || (owner != null && PetRules.inFrontOf(dx, dz, bodyYaw(owner)))) {
                continue;
            }
            BlockPos pos = target.offset(dx, dy, dz);
            if (level.isLoaded(pos) && canLand(mob, level, pos, open, owner)) {
                return Optional.of(new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
            }
        }
        return Optional.empty();
    }

    private static float bodyYaw(Entity owner) {
        return owner instanceof LivingEntity living ? living.yBodyRot : owner.getYRot();
    }

    static boolean canLand(Mob mob, ServerLevel level, BlockPos pos, boolean open, @Nullable Entity owner) {
        PathType type = WalkNodeEvaluator.getPathTypeStatic(new PathfindingContext(level, mob), pos.mutable());
        if (!pathAllowed(mob, level, pos, type, open)) {
            return false;
        }
        AABB box = mob.getBoundingBox().move(pos.getX() + 0.5 - mob.getX(), pos.getY() - mob.getY(), pos.getZ() + 0.5 - mob.getZ());
        if (owner != null && owner.level() == level && box.intersects(owner.getBoundingBox())) {
            return false;
        }
        return level.noCollision(mob, box);
    }

    private static boolean pathAllowed(Mob mob, ServerLevel level, BlockPos pos, PathType type, boolean open) {
        if (type == PathType.WALKABLE) {
            return true;
        }
        if (type == PathType.OPEN) {
            return open;
        }
        // Swimmers may surface in water with air above; lava, fire and everything else is never a landing spot.
        return type == PathType.WATER && mob instanceof PathfinderMob
                && mob.getPathfindingMalus(PathType.WATER) >= 0 && level.getBlockState(pos.above()).isAir();
    }
}
