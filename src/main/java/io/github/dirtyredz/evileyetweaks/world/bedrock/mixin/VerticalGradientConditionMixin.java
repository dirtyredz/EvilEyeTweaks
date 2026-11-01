package io.github.dirtyredz.evileyetweaks.world.bedrock.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dirtyredz.evileyetweaks.world.bedrock.FlatBedrockPolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Replaces the bedrock gradients' anchors where the condition is built ({@code apply}), leaving the
 * record's accessors and codec untouched so data-pack round trips stay vanilla.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$VerticalGradientConditionSource")
public abstract class VerticalGradientConditionMixin {
    @Shadow
    @Final
    private ResourceLocation randomName;

    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/SurfaceRules$VerticalGradientConditionSource;trueAtAndBelow()Lnet/minecraft/world/level/levelgen/VerticalAnchor;"))
    private VerticalAnchor evileye_tweaks$trueAtAndBelow(VerticalAnchor original) {
        return FlatBedrockPolicy.trueAtAndBelow(randomName, original);
    }

    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/SurfaceRules$VerticalGradientConditionSource;falseAtAndAbove()Lnet/minecraft/world/level/levelgen/VerticalAnchor;"))
    private VerticalAnchor evileye_tweaks$falseAtAndAbove(VerticalAnchor original) {
        return FlatBedrockPolicy.falseAtAndAbove(randomName, original);
    }
}
