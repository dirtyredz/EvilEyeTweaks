package io.github.dirtyredz.evileyetweaks.inventory.actions.mixin;

import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Inspect double-chest backing identities without trusting an opaque compound container. */
@Mixin(CompoundContainer.class)
public interface CompoundContainerAccess {
    @Accessor("container1") Container evileye$first();
    @Accessor("container2") Container evileye$second();
}
