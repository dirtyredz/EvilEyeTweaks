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
    private static final ModConfigSpec.BooleanValue AUTO_REFILL;
    private static volatile boolean autoRefill = true;
    private static final ModConfigSpec.BooleanValue TRANSFERS;
    private static final ModConfigSpec.BooleanValue SORTING;
    private static volatile boolean sorting = true;
    public static boolean sorting() { return sorting; }
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DENIED_MENUS;
    private static volatile boolean transfers = true;
    private static volatile List<String> deniedMenus = io.github.dirtyredz.evileyetweaks.inventory.actions.MenuDenyPolicy.DEFAULT;
    public static boolean transfers() { return transfers; }
    public static List<String> deniedMenus() { return deniedMenus; }
    public static boolean autoRefill() { return autoRefill; }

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

    private static final AttributeSettings.Spec ATTRIBUTES;
    private static final BedrockSettings.Spec BEDROCK;
    private static final TimeSettings.Spec TIME;
    private static final ExperienceSettings.Spec EXPERIENCE;
    private static final DespawnSettings.Spec DESPAWN;
    private static final PetSettings.Spec PETS;
    private static final TreeSettings.Spec TREES;
    private static final MovementSettings.Spec MOVEMENT;
    private static final CosmeticArmorSettings.Spec COSMETIC_ARMOR;

    private static volatile AttributeSettings attributes = AttributeSettings.DEFAULT;
    private static volatile BedrockSettings bedrock = BedrockSettings.DEFAULT;
    private static volatile TimeSettings time = TimeSettings.DEFAULT;
    private static volatile ExperienceSettings experience = ExperienceSettings.DEFAULT;
    private static volatile DespawnSettings despawn = DespawnSettings.DEFAULT;
    private static volatile PetSettings pets = PetSettings.DEFAULT;
    private static volatile TreeSettings trees = TreeSettings.DEFAULT;
    private static volatile MovementSettings movement = MovementSettings.DEFAULT;
    private static volatile CosmeticArmorSettings cosmeticArmor = CosmeticArmorSettings.DEFAULT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("sorting");
        SORTING = builder.define("enabled", true);
        builder.pop();
        builder.push("transfer");
        TRANSFERS = builder.define("enabled", true);
        DENIED_MENUS = builder.defineListAllowEmpty("deniedMenus", deniedMenus, () -> "example:menu",
                value -> value instanceof String text && text.contains(":"));
        builder.pop();
        builder.push("refill");
        AUTO_REFILL = builder.comment("Allow negotiated clients to opt into hand refill and near-break tool swaps.").define("enabled", true);
        builder.pop();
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

        // Wave 4 sections: each settings record defines and reads its own section.
        ATTRIBUTES = new AttributeSettings.Spec(builder);
        BEDROCK = new BedrockSettings.Spec(builder);
        TIME = new TimeSettings.Spec(builder);
        EXPERIENCE = new ExperienceSettings.Spec(builder);
        DESPAWN = new DespawnSettings.Spec(builder);
        PETS = new PetSettings.Spec(builder);
        TREES = new TreeSettings.Spec(builder);
        MOVEMENT = new MovementSettings.Spec(builder);
        COSMETIC_ARMOR = new CosmeticArmorSettings.Spec(builder);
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

    public static AttributeSettings attributes() {
        return attributes;
    }

    public static BedrockSettings bedrock() {
        return bedrock;
    }

    public static TimeSettings time() {
        return time;
    }

    public static ExperienceSettings experience() {
        return experience;
    }

    public static DespawnSettings despawn() {
        return despawn;
    }

    public static PetSettings pets() {
        return pets;
    }

    public static TreeSettings trees() {
        return trees;
    }

    public static MovementSettings movement() {
        return movement;
    }

    public static CosmeticArmorSettings cosmeticArmor() {
        return cosmeticArmor;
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

    /** Replaces the bedrock snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyBedrock(BedrockSettings settings) {
        bedrock = settings;
    }

    /** Replaces the time snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyTime(TimeSettings settings) {
        time = settings;
    }

    /** Replaces the experience snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyExperience(ExperienceSettings settings) {
        experience = settings;
    }

    /** Replaces the despawn snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyDespawn(DespawnSettings settings) {
        despawn = settings;
    }

    /** Replaces the pets snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyPet(PetSettings settings) {
        pets = settings;
    }

    /** Replaces the trees snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyTree(TreeSettings settings) {
        trees = settings;
    }

    /** Replaces the cosmetic armour snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyCosmeticArmor(CosmeticArmorSettings settings) {
        cosmeticArmor = settings;
    }


    /** Replaces the movement snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyMovement(MovementSettings settings) {
        movement = settings;
    }

    /** Rebuilds every snapshot from the loaded spec (defaults until the file has loaded). */
    public static void reload() {
        if (!SPEC.isLoaded()) {
            furnace = FurnaceSettings.DEFAULT;
            doors = DoorSettings.DEFAULT;
            pickup = PickupSettings.DEFAULT;
            food = FoodSettings.DEFAULT;
            attributes = AttributeSettings.DEFAULT;
            bedrock = BedrockSettings.DEFAULT;
            time = TimeSettings.DEFAULT;
            experience = ExperienceSettings.DEFAULT;
            despawn = DespawnSettings.DEFAULT;
            pets = PetSettings.DEFAULT;
            trees = TreeSettings.DEFAULT;
            movement = MovementSettings.DEFAULT;
            cosmeticArmor = CosmeticArmorSettings.DEFAULT;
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
        attributes = ATTRIBUTES.read();
        bedrock = BEDROCK.read();
        time = TIME.read();
        experience = EXPERIENCE.read();
        despawn = DESPAWN.read();
        pets = PETS.read();
        trees = TREES.read();
        movement = MOVEMENT.read();
        cosmeticArmor = COSMETIC_ARMOR.read();
        autoRefill = AUTO_REFILL.get();
        sorting = SORTING.get();
        transfers = TRANSFERS.get();
        deniedMenus = List.copyOf(DENIED_MENUS.get());
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }
}
