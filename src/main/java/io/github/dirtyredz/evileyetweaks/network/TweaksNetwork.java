package io.github.dirtyredz.evileyetweaks.network;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.food.FoodSnapshotPayload;
import io.github.dirtyredz.evileyetweaks.inventory.crafting.CraftingActionPayload;
import io.github.dirtyredz.evileyetweaks.pickup.PickupReceiptPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The mod's payload protocol. Every payload is optional: vanilla clients and clients without the mod
 * connect normally, and the server only sends to connections that negotiated the channel.
 */
public final class TweaksNetwork {
    public static final String PROTOCOL_VERSION = "2";

    private TweaksNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(EvilEyeTweaks.MOD_ID).versioned(PROTOCOL_VERSION).optional();
        registrar.playToClient(PickupReceiptPayload.TYPE, PickupReceiptPayload.STREAM_CODEC, PickupReceiptPayload::handle);
        registrar.playToClient(FoodSnapshotPayload.TYPE, FoodSnapshotPayload.STREAM_CODEC, FoodSnapshotPayload::handle);
        registrar.playToServer(CraftingActionPayload.TYPE, CraftingActionPayload.STREAM_CODEC, CraftingActionPayload::handle);
    }
}
