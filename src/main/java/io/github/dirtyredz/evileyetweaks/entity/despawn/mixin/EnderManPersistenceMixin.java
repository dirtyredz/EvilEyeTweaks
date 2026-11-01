package io.github.dirtyredz.evileyetweaks.entity.despawn.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A carried block no longer keeps an enderman from despawning; the block drops when it does. */
@Mixin(EnderMan.class)
public abstract class EnderManPersistenceMixin {
    @ModifyExpressionValue(method = "requiresCustomPersistence", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/EnderMan;getCarriedBlock()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState evileye_tweaks$ignoreCarriedBlock(BlockState carried) {
        return MobDespawnHooks.carriedBlockKeepsEnderman() ? carried : null;
    }
}
