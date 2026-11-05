package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Registers the common configuration ({@code evileye_tweaks-common.toml}) and publishes immutable
 * settings snapshots. Each settings record defines and reads its own section; this class only composes
 * the specs, in file order, and reloads them. Feature code reads the snapshots, never the spec.
 */
public final class TweaksConfig {
    public static final ModConfigSpec SPEC;

    private static final InventoryActionSettings.Spec INVENTORY_ACTIONS;
    private static final FurnaceSettings.Spec FURNACE;
    private static final DoorSettings.Spec DOORS;
    private static final PickupSettings.Spec PICKUP;
    private static final FoodSettings.Spec FOOD;
    private static final AttributeSettings.Spec ATTRIBUTES;
    private static final BedrockSettings.Spec BEDROCK;
    private static final TimeSettings.Spec TIME;
    private static final ExperienceSettings.Spec EXPERIENCE;
    private static final DespawnSettings.Spec DESPAWN;
    private static final PetSettings.Spec PETS;
    private static final TreeSettings.Spec TREES;
    private static final MovementSettings.Spec MOVEMENT;
    private static final CosmeticArmorSettings.Spec COSMETIC_ARMOR;

    private static volatile InventoryActionSettings inventoryActions = InventoryActionSettings.DEFAULT;
    private static volatile FurnaceSettings furnace = FurnaceSettings.DEFAULT;
    private static volatile DoorSettings doors = DoorSettings.DEFAULT;
    private static volatile PickupSettings pickup = PickupSettings.DEFAULT;
    private static volatile FoodSettings food = FoodSettings.DEFAULT;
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
        // Section order is the order in the generated toml; keep it stable.
        INVENTORY_ACTIONS = new InventoryActionSettings.Spec(builder);
        FURNACE = new FurnaceSettings.Spec(builder);
        DOORS = new DoorSettings.Spec(builder);
        PICKUP = new PickupSettings.Spec(builder);
        FOOD = new FoodSettings.Spec(builder);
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

    public static InventoryActionSettings inventoryActions() {
        return inventoryActions;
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

    /** Replaces the inventory action snapshot; GameTests use this around a batch, then {@link #reload()}. */
    public static void applyInventoryActions(InventoryActionSettings settings) {
        inventoryActions = settings;
    }

    /** Rebuilds every snapshot from the loaded spec (defaults until the file has loaded). */
    public static void reload() {
        if (!SPEC.isLoaded()) {
            inventoryActions = InventoryActionSettings.DEFAULT;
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
        inventoryActions = INVENTORY_ACTIONS.read();
        furnace = FURNACE.read();
        doors = DOORS.read();
        pickup = PICKUP.read();
        food = FOOD.read();
        attributes = ATTRIBUTES.read();
        bedrock = BEDROCK.read();
        time = TIME.read();
        experience = EXPERIENCE.read();
        despawn = DESPAWN.read();
        pets = PETS.read();
        trees = TREES.read();
        movement = MOVEMENT.read();
        cosmeticArmor = COSMETIC_ARMOR.read();
    }

    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }
}
