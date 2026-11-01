package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Turns off vanilla's shoulder-pet drops on any fall, water, flight, sleep (player tick) and any hit;
 * {@code ShoulderPets} applies the configured rules instead. The riptide drop is left as vanilla.
 */
@Mixin(Player.class)
public abstract class PlayerShoulderMixin {
    @WrapOperation(method = {"aiStep", "hurt"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;removeEntitiesOnShoulder()V"))
    private void evileye_tweaks$keepShoulderPets(Player player, Operation<Void> original) {
        // Vanilla's own drop rules are replaced; see ShoulderPets.
    }
}
