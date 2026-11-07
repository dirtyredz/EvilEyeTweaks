package io.github.dirtyredz.evileyetweaks.integration;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Sinks client presentation mods register (by inter-mod message, routed by {@link InterModMessages}) to receive
 * payload data, so neither mod compiles against the other. Contract:
 *
 * <ul>
 *   <li>{@code pickup_receipts}: a {@code Supplier} of {@code Consumer<ItemStack>}; receives a copy of each stack
 *       absorbed outside the player inventory (count = amount).</li>
 *   <li>{@code food_snapshots}: a {@code Supplier} of {@code BiConsumer<Float, Float>}; receives
 *       (saturation, exhaustion) whenever the server reports a change.</li>
 *   <li>{@code cosmetic_armor_display_v1}: a {@code Supplier} of {@code BiConsumer<UUID, CompoundTag>}; receives a
 *       player's cosmetic armour display document {@code {Removed, SkinMask, Items: [{Slot 0..3 feet..head, ...stack}]}}.</li>
 *   <li>{@code equipment_storage_status_v1}: a {@code Supplier} of {@code Consumer<String>}; receives the target token
 *       ({@code equipment}, {@code backpack}, {@code ender}, {@code trash}) of a refused panel tab switch.</li>
 *   <li>{@code recipe_fill_status_v1}: a {@code Supplier} of {@code Consumer<String>}; receives the outcome of each recipe
 *       fill request ({@code filled}, {@code missing}, {@code no_space}, {@code limit}, {@code blocked}, {@code stale},
 *       {@code unsupported}).</li>
 * </ul>
 *
 * Sinks run on the client main thread. Without a registered sink the payloads are dropped.
 */
public final class ClientSinks {
    public static final String PICKUP_RECEIPTS = "pickup_receipts";
    public static final String FOOD_SNAPSHOTS = "food_snapshots";
    public static final String COSMETIC_ARMOR_DISPLAY = "cosmetic_armor_display_v1";
    public static final String EQUIPMENT_STORAGE_STATUS = "equipment_storage_status_v1";
    public static final String RECIPE_FILL_STATUS = "recipe_fill_status_v1";

    private static volatile Consumer<ItemStack> pickupSink;
    private static volatile BiConsumer<Float, Float> foodSink;
    private static volatile BiConsumer<UUID, CompoundTag> cosmeticSink;
    private static volatile Consumer<String> storageStatusSink;
    private static volatile Consumer<String> recipeFillStatusSink;

    private ClientSinks() {
    }

    @SuppressWarnings("unchecked")
    static boolean acceptPickup(Object sink) {
        if (sink instanceof Consumer<?> consumer) {
            pickupSink = (Consumer<ItemStack>) consumer;
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static boolean acceptFood(Object sink) {
        if (sink instanceof BiConsumer<?, ?> consumer) {
            foodSink = (BiConsumer<Float, Float>) consumer;
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static boolean acceptCosmeticArmor(Object sink) {
        if (sink instanceof BiConsumer<?, ?> consumer) {
            cosmeticSink = (BiConsumer<UUID, CompoundTag>) consumer;
            return true;
        }
        return false;
    }

    public static void deliverPickup(ItemStack stack) {
        Consumer<ItemStack> sink = pickupSink;
        if (sink != null) {
            sink.accept(stack);
        }
    }

    public static void deliverFood(float saturation, float exhaustion) {
        BiConsumer<Float, Float> sink = foodSink;
        if (sink != null) {
            sink.accept(saturation, exhaustion);
        }
    }

    public static void deliverCosmeticArmor(UUID player, CompoundTag display) {
        BiConsumer<UUID, CompoundTag> sink = cosmeticSink;
        if (sink != null) {
            sink.accept(player, display);
        }
    }

    @SuppressWarnings("unchecked")
    static boolean acceptStorageStatus(Object sink) {
        if (sink instanceof Consumer<?> consumer) {
            storageStatusSink = (Consumer<String>) consumer;
            return true;
        }
        return false;
    }

    public static void deliverStorageStatus(String target) {
        Consumer<String> sink = storageStatusSink;
        if (sink != null) {
            sink.accept(target);
        }
    }

    @SuppressWarnings("unchecked")
    static boolean acceptRecipeFillStatus(Object sink) {
        if (sink instanceof Consumer<?> consumer) {
            recipeFillStatusSink = (Consumer<String>) consumer;
            return true;
        }
        return false;
    }

    public static void deliverRecipeFillStatus(String outcome) {
        Consumer<String> sink = recipeFillStatusSink;
        if (sink != null) {
            sink.accept(outcome);
        }
    }
}
