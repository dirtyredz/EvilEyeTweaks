package io.github.dirtyredz.evileyetweaks.entity.attributes.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes the final range fields of a {@link RangedAttribute}; used once at startup. */
@Mixin(RangedAttribute.class)
public interface RangedAttributeAccessor {
    @Mutable
    @Accessor("minValue")
    void evileye_tweaks$setMinValue(double value);

    @Mutable
    @Accessor("maxValue")
    void evileye_tweaks$setMaxValue(double value);
}
