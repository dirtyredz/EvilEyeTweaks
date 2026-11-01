package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Vanilla's protected "drop shoulder pets" for {@code ShoulderPets}. */
@Mixin(Player.class)
public interface PlayerShoulderAccessor {
    @Invoker("removeEntitiesOnShoulder")
    void evileye_tweaks$removeEntitiesOnShoulder();
}
