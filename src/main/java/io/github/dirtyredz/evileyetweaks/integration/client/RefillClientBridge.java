package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.inventory.refill.RefillPreferencesPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.BooleanSupplier;
import java.util.function.BiConsumer;

/** Physical-client-only optional transport; no dependency on Evil Eye Client classes. */
public final class RefillClientBridge {
    private RefillClientBridge() { }

    public static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded("evileye_client")) return;
        BooleanSupplier available = RefillClientBridge::available;
        BiConsumer<Boolean, Boolean> preferences = (enabled, suspended) -> {
            if (available()) PacketDistributor.sendToServer(new RefillPreferencesPayload(enabled, suspended));
        };
        InterModComms.sendTo("evileye_client", "refill_available_v1", () -> available);
        InterModComms.sendTo("evileye_client", "refill_preferences_v1", () -> preferences);
    }

    private static boolean available() {
        var connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(RefillPreferencesPayload.TYPE);
    }
}
