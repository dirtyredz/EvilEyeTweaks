package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.pets.PetTeleportSearch;
import io.github.dirtyredz.evileyetweaks.entity.pets.TamablePet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * A pet that falls behind its owner teleports to a spot found by {@link PetTeleportSearch} (behind or
 * beside the owner, with fallbacks to ground level) instead of vanilla's ten tries; also holds the
 * injured-pet teleport cooldown.
 */
@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin implements TamablePet {
    @Unique
    private long evileye_tweaks$lastInjuredTeleport = Long.MIN_VALUE;

    @Shadow
    private void teleportToAroundBlockPos(BlockPos pos) {
        throw new AssertionError("shadowed");
    }

    @Shadow
    protected abstract boolean canFlyToOwner();

    @Override
    public long evileye_tweaks$lastInjuredTeleport() {
        return evileye_tweaks$lastInjuredTeleport;
    }

    @Override
    public void evileye_tweaks$setLastInjuredTeleport(long gameTime) {
        evileye_tweaks$lastInjuredTeleport = gameTime;
    }

    @Override
    public void evileye_tweaks$teleportNear(BlockPos pos) {
        teleportToAroundBlockPos(pos);
    }

    @Override
    public boolean evileye_tweaks$canFlyToOwner() {
        return canFlyToOwner();
    }

    @Inject(method = "teleportToAroundBlockPos", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$saferTeleport(BlockPos pos, CallbackInfo ci) {
        TamableAnimal self = (TamableAnimal) (Object) this;
        if (!TweaksConfig.pets().followFailedTeleport() || !(self.level() instanceof ServerLevel level)) {
            return;
        }
        Optional<Vec3> spot = PetTeleportSearch.find(self, level, pos, null, self.getOwner());
        spot.ifPresent(v -> {
            self.teleportTo(v.x, v.y, v.z);
            self.getNavigation().stop();
        });
        ci.cancel();
    }
}
