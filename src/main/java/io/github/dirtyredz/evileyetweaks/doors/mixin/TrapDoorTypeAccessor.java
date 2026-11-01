package io.github.dirtyredz.evileyetweaks.doors.mixin;

import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** {@code TrapDoorBlock.getType()} is protected; the classifier needs it for the hand-openable check. */
@Mixin(TrapDoorBlock.class)
public interface TrapDoorTypeAccessor {
    @Invoker("getType")
    BlockSetType evileye_tweaks$getType();
}
