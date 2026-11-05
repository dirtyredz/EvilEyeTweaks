package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Validated furnace switches. Which items count as forced fuel is data-driven
 * (the {@code fuelgoeshere:forced_fuels} item tag), not configuration.
 */
public record FurnaceSettings(boolean forceFuelRouting) {
    public static final FurnaceSettings DEFAULT = new FurnaceSettings(true);

    /** The {@code [furnace]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue forceFuelRouting;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("furnace");
            forceFuelRouting = builder
                    .comment("Shift-clicking an item in the fuelgoeshere:forced_fuels tag (coal and charcoal by default)",
                            "sends it to the fuel slot even when it could be smelted, as long as the fuel slot is empty",
                            "or holds the same item with room left.")
                    .translation("evileye_tweaks.configuration.forceFuelRouting")
                    .define("forceFuelRouting", DEFAULT.forceFuelRouting());
            builder.pop();
        }

        FurnaceSettings read() {
            return new FurnaceSettings(forceFuelRouting.get());
        }
    }
}
