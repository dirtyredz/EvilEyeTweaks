package io.github.dirtyredz.evileyetweaks.entity.pets;

import com.mojang.logging.LogUtils;
import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.Optional;

/**
 * A following pet whose chunk is about to unload is moved to its owner first (Companion), so walking
 * away from a pet that got stuck does not leave it behind in unloaded land. Called by
 * {@code mixin/PersistentEntitySectionManagerMixin} with the entities of chunks that unload this tick.
 */
public final class ChunkUnloadRescue {
    private static final Logger LOG = LogUtils.getLogger();

    private ChunkUnloadRescue() {
    }

    public static boolean enabled() {
        return TweaksConfig.pets().chunkUnloadTeleport();
    }

    /** One entity about to be unloaded with its chunk. */
    public static void beforeUnload(Object entity) {
        if (!(entity instanceof Mob mob) || !(entity instanceof OwnableEntity) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        PetSettings settings = TweaksConfig.pets();
        ServerPlayer owner = PetOwnership.onlineOwner(mob);
        if (owner == null || owner.level() != level || !PetOwnership.shouldFollow(owner, mob, settings)) {
            return;
        }
        Optional<Vec3> spot = PetTeleportSearch.find(mob, level, owner.blockPosition(), null, owner);
        if (spot.isPresent()) {
            mob.teleportTo(spot.get().x, spot.get().y, spot.get().z);
            return;
        }
        if (!mob.randomTeleport(owner.getX(), owner.getY(), owner.getZ(), false) && settings.logFailedTeleports()) {
            LOG.warn("Failed to teleport {}({}) from {} {} to {}", mob.getName().getString(),
                    BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), level.dimension().location(),
                    mob.blockPosition().toShortString(), owner.blockPosition().toShortString());
        }
    }
}
