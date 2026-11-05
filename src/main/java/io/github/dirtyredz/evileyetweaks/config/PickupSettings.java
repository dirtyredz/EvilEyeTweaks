package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Pick-up receipt switches.
 *
 * @param backpackReceipts tell the client about items another mod absorbed from an item entity during
 *                         pick-up (backpacks, Dank Storage pick-up modes); the vanilla take packet only
 *                         reports what reached the player inventory
 */
public record PickupSettings(boolean backpackReceipts) {
    public static final PickupSettings DEFAULT = new PickupSettings(true);

    /** The {@code [pickup]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue backpackReceipts;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("pickup");
            backpackReceipts = builder
                    .comment("Tell clients with Evil Eye Client about items a backpack or similar mod took from an item",
                            "entity while it was being picked up, so the pick-up log shows them too.")
                    .translation("evileye_tweaks.configuration.backpackReceipts")
                    .define("backpackReceipts", DEFAULT.backpackReceipts());
            builder.pop();
        }

        PickupSettings read() {
            return new PickupSettings(backpackReceipts.get());
        }
    }
}
