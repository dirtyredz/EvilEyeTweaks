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
    private static final ModConfigSpec.BooleanValue BACKPACK_RECEIPTS;
    private static final ModConfigSpec.BooleanValue SYNC_FOOD_SNAPSHOTS;

    private static volatile FurnaceSettings furnace = FurnaceSettings.DEFAULT;
    private static volatile DoorSettings doors = DoorSettings.DEFAULT;
    private static volatile PickupSettings pickup = PickupSettings.DEFAULT;
    private static volatile FoodSettings food = FoodSettings.DEFAULT;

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

        builder.push("pickup");
        BACKPACK_RECEIPTS = builder
                .comment("Tell clients with Evil Eye Client about items a backpack or similar mod took from an item",
                        "entity while it was being picked up, so the pick-up log shows them too.")
                .translation("evileye_tweaks.configuration.backpackReceipts")
                .define("backpackReceipts", PickupSettings.DEFAULT.backpackReceipts());
        builder.pop();

        builder.push("food");
        SYNC_FOOD_SNAPSHOTS = builder
                .comment("Send each player's saturation and exhaustion to clients with Evil Eye Client when they change,",
                        "so food overlays show the real values.")
                .translation("evileye_tweaks.configuration.syncFoodSnapshots")
                .define("syncFoodSnapshots", FoodSettings.DEFAULT.syncFoodSnapshots());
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

    public static PickupSettings pickup() {
        return pickup;
    }

    public static FoodSettings food() {
        return food;
    }

    /** Replaces the furnace snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyFurnace(FurnaceSettings settings) {
        furnace = settings;
    }

    /** Replaces the door snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyDoors(DoorSettings settings) {
        doors = settings;
    }

    /** Replaces the pick-up snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyPickup(PickupSettings settings) {
        pickup = settings;
    }

    /** Replaces the food snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyFood(FoodSettings settings) {
        food = settings;
    }

    /** Rebuilds every snapshot from the loaded spec (defaults until the file has loaded). */
    public static void reload() {
        if (!SPEC.isLoaded()) {
            furnace = FurnaceSettings.DEFAULT;
            doors = DoorSettings.DEFAULT;
            pickup = PickupSettings.DEFAULT;
            food = FoodSettings.DEFAULT;
            return;
        }
        furnace = new FurnaceSettings(FORCE_FUEL_ROUTING.get());
        Set<String> blacklist = new HashSet<>();
        for (String id : BLACKLIST.get()) {
            blacklist.add(id.strip());
        }
        doors = new DoorSettings(ENABLE_DOORS.get(), ENABLE_FENCE_GATES.get(), ENABLE_TRAPDOORS.get(),
                ENABLE_RECURSIVE.get(), RADIUS.get(), blacklist);
        pickup = new PickupSettings(BACKPACK_RECEIPTS.get());
        food = new FoodSettings(SYNC_FOOD_SNAPSHOTS.get());
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }
}
