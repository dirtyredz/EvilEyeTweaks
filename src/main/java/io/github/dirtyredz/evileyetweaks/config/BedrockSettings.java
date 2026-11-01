package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Flat bedrock switch (Flat Bedrock replacement): the {@code minecraft:bedrock_floor} and
 * {@code minecraft:bedrock_roof} surface gradients become a single layer in newly generated chunks.
 */
public record BedrockSettings(boolean flatBedrock) {
    public static final BedrockSettings DEFAULT = new BedrockSettings(true);

    /** The {@code [bedrock]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue flatBedrock;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("bedrock");
            flatBedrock = builder
                    .comment("Generate the bedrock floor (and the Nether roof) as one flat layer instead of a five-layer",
                            "gradient. Only newly generated chunks change; existing terrain is left as it is.")
                    .translation("evileye_tweaks.configuration.flatBedrock")
                    .define("flatBedrock", DEFAULT.flatBedrock());
            builder.pop();
        }

        BedrockSettings read() {
            return new BedrockSettings(flatBedrock.get());
        }
    }
}
