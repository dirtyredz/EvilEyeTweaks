package io.github.dirtyredz.evileyetweaks.doors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.kinds.OptionalBox;
import io.github.dirtyredz.evileyetweaks.doors.DoorPropagationService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.Set;

/**
 * The two places a mob's door AI changes a door: remembering a door it opened or walks through (the
 * door is open by then), and closing doors behind it. No local capture: both seams use only the
 * method's own arguments.
 */
@Mixin(InteractWithDoor.class)
abstract class VillagerDoorMixin {
    @Inject(method = "rememberDoorToClose", at = @At("HEAD"))
    private static void evileye_tweaks$syncOpenedDoor(MemoryAccessor<OptionalBox.Mu, Set<GlobalPos>> doorsToClose,
                                                      Optional<Set<GlobalPos>> doorPositions, ServerLevel level,
                                                      BlockPos pos,
                                                      CallbackInfoReturnable<Optional<Set<GlobalPos>>> cir) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock && state.hasProperty(BlockStateProperties.OPEN)) {
            DoorPropagationService.propagate(level, pos, state.getValue(BlockStateProperties.OPEN), null);
        }
    }

    @WrapOperation(method = "closeDoorsThatIHaveOpenedOrPassedThrough",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/DoorBlock;setOpen(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Z)V"))
    private static void evileye_tweaks$syncClosedDoor(DoorBlock door, Entity entity, Level level, BlockState state,
                                                      BlockPos pos, boolean open, Operation<Void> original) {
        original.call(door, entity, level, state, pos, open);
        if (level instanceof ServerLevel server) {
            DoorPropagationService.propagate(server, pos, open, entity);
        }
    }
}
