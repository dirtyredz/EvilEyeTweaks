package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Movement rules.
 *
 * @param slowFallingMinDrop blocks a player must have fallen before Slow Falling's reduced gravity applies;
 *                           0 is vanilla (the effect floats from the first tick)
 */
public record MovementSettings(double slowFallingMinDrop) {
    public static final double MAX_MIN_DROP = 256.0;
    public static final MovementSettings DEFAULT = new MovementSettings(3.0);

    public MovementSettings {
        if (!(slowFallingMinDrop >= 0 && slowFallingMinDrop <= MAX_MIN_DROP)) {
            throw new IllegalArgumentException("slowFallingMinDrop out of range: " + slowFallingMinDrop);
        }
    }

    /** The {@code [movement]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.DoubleValue slowFallingMinDrop;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("movement");
            slowFallingMinDrop = builder
                    .comment("Blocks a player must have fallen before the Slow Falling effect (any source) slows the fall.",
                            "Stairs, slabs and small step-downs then behave normally. Fall damage stays prevented while the",
                            "effect lasts. 0 is vanilla. Read on the client too, so keep it equal on both sides.")
                    .translation("evileye_tweaks.configuration.slowFallingMinDrop")
                    .defineInRange("slowFallingMinDrop", DEFAULT.slowFallingMinDrop(), 0.0, MAX_MIN_DROP);
            builder.pop();
        }

        MovementSettings read() {
            return new MovementSettings(slowFallingMinDrop.get());
        }
    }
}
