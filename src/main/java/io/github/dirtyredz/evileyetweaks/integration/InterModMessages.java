package io.github.dirtyredz.evileyetweaks.integration;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.client.EquipmentClientBridge;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Predicate;

/**
 * Routes inter-mod messages sent to {@code evileye_tweaks} to the class responsible for each contract. Contracts
 * live with their handlers: {@link ClientSinks} (display sinks) and {@link EquipmentClientBridge} (the equipment
 * screen factory, client only). A message of the wrong shape, or for a client contract on a dedicated server, is
 * logged and ignored.
 */
public final class InterModMessages {
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);

    private InterModMessages() {
    }

    public static void onProcess(InterModProcessEvent event) {
        InterModComms.getMessages(EvilEyeTweaks.MOD_ID).forEach(message -> {
            Object payload = message.messageSupplier().get();
            Predicate<Object> handler = switch (message.method()) {
                case ClientSinks.PICKUP_RECEIPTS -> ClientSinks::acceptPickup;
                case ClientSinks.FOOD_SNAPSHOTS -> ClientSinks::acceptFood;
                case ClientSinks.COSMETIC_ARMOR_DISPLAY -> ClientSinks::acceptCosmeticArmor;
                case EquipmentClientBridge.SCREEN_FACTORY -> FMLEnvironment.dist.isClient() ? EquipmentClientBridge::acceptScreenFactory : null;
                default -> null;
            };
            if (handler == null) {
                LOGGER.warn("Ignoring inter-mod message {} from {}", message.method(), message.senderModId());
            } else if (!handler.test(payload)) {
                LOGGER.warn("Ignoring {} from {}: unexpected value {}", message.method(), message.senderModId(),
                        payload == null ? "null" : payload.getClass().getName());
            }
        });
    }
}
