package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Registers the common configuration ({@code evileye_tweaks-common.toml}) and publishes immutable
 * settings snapshots. Feature code reads the snapshots, never the spec.
 */
public final class TweaksConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue FORCE_FUEL_ROUTING;

    private static volatile FurnaceSettings furnace = FurnaceSettings.DEFAULT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("furnace");
        FORCE_FUEL_ROUTING = builder
                .comment("Shift-clicking an item in the fuelgoeshere:forced_fuels tag (coal and charcoal by default)",
                        "sends it to the fuel slot even when it could be smelted, as long as the fuel slot is empty",
                        "or holds the same item with room left.")
                .translation("evileye_tweaks.configuration.forceFuelRouting")
                .define("forceFuelRouting", FurnaceSettings.DEFAULT.forceFuelRouting());
        builder.pop();
        SPEC = builder.build();
    }

    private TweaksConfig() {
    }

    public static FurnaceSettings furnace() {
        return furnace;
    }

    /** Replaces the furnace snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyFurnace(FurnaceSettings settings) {
        furnace = settings;
    }

    /** Rebuilds every snapshot from the loaded spec (defaults until the file has loaded). */
    public static void reload() {
        if (!SPEC.isLoaded()) {
            furnace = FurnaceSettings.DEFAULT;
            return;
        }
        furnace = new FurnaceSettings(FORCE_FUEL_ROUTING.get());
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }
}
