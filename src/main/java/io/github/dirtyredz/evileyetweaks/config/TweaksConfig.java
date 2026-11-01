package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Registers the common configuration ({@code evileye_tweaks-common.toml}) and publishes immutable
 * settings snapshots. Feature code reads the snapshots, never the spec.
 */
public final class TweaksConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue FORCE_FUEL_ROUTING;
    private static final ModConfigSpec.BooleanValue ENABLE_DOORS;
    private static final ModConfigSpec.BooleanValue ENABLE_FENCE_GATES;
    private static final ModConfigSpec.BooleanValue ENABLE_TRAPDOORS;
    private static final ModConfigSpec.BooleanValue ENABLE_RECURSIVE;
    private static final ModConfigSpec.IntValue RADIUS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    private static volatile FurnaceSettings furnace = FurnaceSettings.DEFAULT;
    private static volatile DoorSettings doors = DoorSettings.DEFAULT;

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

        builder.push("doors");
        DoorSettings d = DoorSettings.DEFAULT;
        ENABLE_DOORS = builder
                .comment("Opening or closing a door also opens or closes matching doors beside it.")
                .translation("evileye_tweaks.configuration.enableDoors")
                .define("enableDoors", d.doors());
        ENABLE_FENCE_GATES = builder
                .comment("Fence gates of the same kind open together (only gates parallel or opposite to the one used change).")
                .translation("evileye_tweaks.configuration.enableFenceGates")
                .define("enableFenceGates", d.fenceGates());
        ENABLE_TRAPDOORS = builder
                .comment("Trapdoors of the same kind open together.")
                .translation("evileye_tweaks.configuration.enableTrapdoors")
                .define("enableTrapdoors", d.trapdoors());
        ENABLE_RECURSIVE = builder
                .comment("Follow chains of touching matching blocks instead of only the direct neighbours.")
                .translation("evileye_tweaks.configuration.enableRecursiveOpening")
                .define("enableRecursiveOpening", d.recursive());
        RADIUS = builder
                .comment("Chained blocks must be closer than this many blocks to the one used.")
                .translation("evileye_tweaks.configuration.recursiveOpeningMaxBlocksDistance")
                .defineInRange("recursiveOpeningMaxBlocksDistance", d.radius(), DoorSettings.MIN_RADIUS, DoorSettings.MAX_RADIUS);
        BLACKLIST = builder
                .comment("Block ids (namespace:path) that never sync.")
                .translation("evileye_tweaks.configuration.doorBlockBlacklist")
                .defineListAllowEmpty("doorBlockBlacklist", List.of(), () -> "minecraft:oak_door",
                        value -> value instanceof String s && s.contains(":"));
        builder.pop();
        SPEC = builder.build();
    }

    private TweaksConfig() {
    }

    public static FurnaceSettings furnace() {
        return furnace;
    }

    public static DoorSettings doors() {
        return doors;
    }

    /** Replaces the furnace snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyFurnace(FurnaceSettings settings) {
        furnace = settings;
    }

    /** Replaces the door snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyDoors(DoorSettings settings) {
        doors = settings;
    }

    /** Rebuilds every snapshot from the loaded spec (defaults until the file has loaded). */
    public static void reload() {
        if (!SPEC.isLoaded()) {
            furnace = FurnaceSettings.DEFAULT;
            doors = DoorSettings.DEFAULT;
            return;
        }
        furnace = new FurnaceSettings(FORCE_FUEL_ROUTING.get());
        Set<String> blacklist = new HashSet<>();
        for (String id : BLACKLIST.get()) {
            blacklist.add(id.strip());
        }
        doors = new DoorSettings(ENABLE_DOORS.get(), ENABLE_FENCE_GATES.get(), ENABLE_TRAPDOORS.get(),
                ENABLE_RECURSIVE.get(), RADIUS.get(), blacklist);
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }
}
