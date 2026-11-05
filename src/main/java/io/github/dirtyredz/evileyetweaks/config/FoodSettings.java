package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Food snapshot switch.
 *
 * @param syncFoodSnapshots send the player's saturation and exhaustion to clients that understand them
 *                          (vanilla only syncs saturation when it reaches or leaves zero, and never
 *                          exhaustion)
 */
public record FoodSettings(boolean syncFoodSnapshots) {
    public static final FoodSettings DEFAULT = new FoodSettings(true);

    /** The {@code [food]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue syncFoodSnapshots;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("food");
            syncFoodSnapshots = builder
                    .comment("Send each player's saturation and exhaustion to clients with Evil Eye Client when they change,",
                            "so food overlays show the real values.")
                    .translation("evileye_tweaks.configuration.syncFoodSnapshots")
                    .define("syncFoodSnapshots", DEFAULT.syncFoodSnapshots());
            builder.pop();
        }

        FoodSettings read() {
            return new FoodSettings(syncFoodSnapshots.get());
        }
    }
}
