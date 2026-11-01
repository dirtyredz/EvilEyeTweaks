package io.github.dirtyredz.evileyetweaks.integration;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.crafting.client.CraftingSender;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * The loader-gated hand-off to client presentation mods. A client mod sends an inter-mod message to
 * {@code evileye_tweaks} during loading, so neither mod compiles against the other. Contract:
 *
 * <ul>
 *   <li>{@code pickup_receipts}: a {@code Supplier} of {@code Consumer<ItemStack>}; receives a copy of
 *       each stack absorbed outside the player inventory (count = amount).</li>
 *   <li>{@code food_snapshots}: a {@code Supplier} of {@code BiConsumer<Float, Float>}; receives
 *       (saturation, exhaustion) whenever the server reports a change.</li>
 *   <li>{@code crafting_sender}: a {@code Supplier} of {@code Consumer<BiPredicate<String, Integer>>}; on a
 *       physical client it is called once with the crafting-action sender (action id, menu slot; returns
 *       false when the server cannot take the request). See {@code inventory/crafting/CraftingAction}.</li>
 * </ul>
 *
 * Sinks run on the client main thread. Without a registered sink the payloads are dropped.
 */
public final class ClientSinks {
    public static final String PICKUP_RECEIPTS = "pickup_receipts";
    public static final String FOOD_SNAPSHOTS = "food_snapshots";
    public static final String CRAFTING_SENDER = "crafting_sender";
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);

    private static volatile Consumer<ItemStack> pickupSink;
    private static volatile BiConsumer<Float, Float> foodSink;

    private ClientSinks() {
    }

    @SuppressWarnings("unchecked")
    public static void onProcess(InterModProcessEvent event) {
        InterModComms.getMessages(EvilEyeTweaks.MOD_ID).forEach(message -> {
            Object sink = message.messageSupplier().get();
            switch (message.method()) {
                case PICKUP_RECEIPTS -> {
                    if (sink instanceof Consumer<?> consumer) {
                        pickupSink = (Consumer<ItemStack>) consumer;
                    } else {
                        reject(message.senderModId(), message.method(), sink);
                    }
                }
                case FOOD_SNAPSHOTS -> {
                    if (sink instanceof BiConsumer<?, ?> consumer) {
                        foodSink = (BiConsumer<Float, Float>) consumer;
                    } else {
                        reject(message.senderModId(), message.method(), sink);
                    }
                }
                case CRAFTING_SENDER -> {
                    if (sink instanceof Consumer<?> consumer && FMLEnvironment.dist.isClient()) {
                        // The sender class touches client code; it is linked only here, on a physical client.
                        BiPredicate<String, Integer> sender = CraftingSender::send;
                        ((Consumer<BiPredicate<String, Integer>>) consumer).accept(sender);
                    } else if (!(sink instanceof Consumer<?>)) {
                        reject(message.senderModId(), message.method(), sink);
                    }
                }
                default -> LOGGER.warn("Ignoring unknown inter-mod message {} from {}", message.method(), message.senderModId());
            }
        });
    }

    private static void reject(String sender, String method, Object sink) {
        LOGGER.warn("Ignoring {} from {}: expected a functional sink, got {}", method, sender,
                sink == null ? "null" : sink.getClass().getName());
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
}
