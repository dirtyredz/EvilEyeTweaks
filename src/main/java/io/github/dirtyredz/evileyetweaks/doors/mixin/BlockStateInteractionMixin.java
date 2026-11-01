package io.github.dirtyredz.evileyetweaks.doors.mixin;

import io.github.dirtyredz.evileyetweaks.doors.ManualDoorHandler;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Observes a finished hand interaction. {@code this} is the (immutable) state that handled it, so the
 * handler compares it with the world afterwards and syncs only a real {@code OPEN} change.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateInteractionMixin {
    @Inject(method = "useWithoutItem", at = @At("RETURN"))
    private void evileye_tweaks$syncPairedDoors(Level level, Player player, BlockHitResult hit,
                                                CallbackInfoReturnable<InteractionResult> cir) {
        ManualDoorHandler.afterUse((BlockState) (Object) this, level, player, hit);
    }
}
