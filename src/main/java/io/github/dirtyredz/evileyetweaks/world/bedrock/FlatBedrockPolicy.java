package io.github.dirtyredz.evileyetweaks.world.bedrock;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.VerticalAnchor;

/**
 * Turns vanilla's bedrock gradients into one layer. Vanilla (and any noise settings that reuse the same
 * random names) builds the floor as {@code verticalGradient("bedrock_floor", bottom, aboveBottom(5))} and
 * the Nether roof as {@code not(verticalGradient("bedrock_roof", belowTop(5), top))}; moving the inner
 * anchor next to the outer one leaves exactly the outermost layer. Evaluated per surface-rule build (once
 * per chunk during generation), never per block.
 */
public final class FlatBedrockPolicy {
    public static final ResourceLocation FLOOR = ResourceLocation.withDefaultNamespace("bedrock_floor");
    public static final ResourceLocation ROOF = ResourceLocation.withDefaultNamespace("bedrock_roof");
    private static final VerticalAnchor FLOOR_LIMIT = VerticalAnchor.aboveBottom(1);
    private static final VerticalAnchor ROOF_LIMIT = VerticalAnchor.belowTop(1);

    private FlatBedrockPolicy() {
    }

    /** The anchor at and below which the gradient is true. */
    public static VerticalAnchor trueAtAndBelow(ResourceLocation randomName, VerticalAnchor original) {
        return enabled() && ROOF.equals(randomName) ? ROOF_LIMIT : original;
    }

    /** The anchor at and above which the gradient is false. */
    public static VerticalAnchor falseAtAndAbove(ResourceLocation randomName, VerticalAnchor original) {
        return enabled() && FLOOR.equals(randomName) ? FLOOR_LIMIT : original;
    }

    private static boolean enabled() {
        return TweaksConfig.bedrock().flatBedrock();
    }
}
