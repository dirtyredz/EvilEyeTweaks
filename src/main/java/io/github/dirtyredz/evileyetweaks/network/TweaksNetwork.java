package io.github.dirtyredz.evileyetweaks.network;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.food.FoodSnapshotPayload;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorSnapshotPayload;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentOpenPayload;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentVisibilityPayload;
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
        event.registrar("inventory_refill").versioned("1").optional().playToServer(
                io.github.dirtyredz.evileyetweaks.inventory.refill.RefillPreferencesPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.refill.RefillPreferencesPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.refill.RefillPreferencesPayload::handle);
        PayloadRegistrar transfers = event.registrar("inventory_transfer").versioned("1").optional();
        transfers.playToClient(io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferStatePayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferStatePayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferStatePayload::handle);
        transfers.playToServer(io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestPayload::handle);
        // Keep v1 registered unchanged for old clients. v2 is an additional negotiated capability.
        event.registrar("inventory_transfer_v2").versioned("2").optional().playToServer(
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestV2Payload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestV2Payload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestV2Payload::handle);
        PayloadRegistrar sorting = event.registrar("inventory_sort").versioned("2").optional();
        sorting.playToClient(io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload::handle);
        sorting.playToServer(io.github.dirtyredz.evileyetweaks.inventory.sorting.SortRequestPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.sorting.SortRequestPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.sorting.SortRequestPayload::handle);
        // Embedded storage tabs: their own optional channel, so equipment-v1 and the global protocol stay unchanged.
        PayloadRegistrar storage = event.registrar("equipment_storage").versioned("1").optional();
        storage.playToServer(io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload::handle);
        storage.playToClient(io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageStatePayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageStatePayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageStatePayload::handle);
        // The panel Trash Can (0.13.0): its own optional channel, so storage-v1 keeps its wire format and a client can
        // tell from the negotiated channels whether this server embeds the trash.
        event.registrar("equipment_trash").versioned("1").optional().playToServer(
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentTrashRequestPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentTrashRequestPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentTrashRequestPayload::handle);
        // Recipe fill from carried storage (0.14.0): its own optional channel; every existing version is unchanged.
        PayloadRegistrar recipeFill = event.registrar("recipe_fill").versioned("1").optional();
        recipeFill.playToClient(io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload::handle);
        recipeFill.playToServer(io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload::handle);
        recipeFill.playToClient(io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillResultPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillResultPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillResultPayload::handle);
        // Dank contents for client-side availability checks on a dedicated server (0.14.2): its own optional channel.
        event.registrar("dank_contents").versioned("1").optional().playToClient(
                io.github.dirtyredz.evileyetweaks.integration.dank.remote.DankContentsPayload.TYPE,
                io.github.dirtyredz.evileyetweaks.integration.dank.remote.DankContentsPayload.STREAM_CODEC,
                io.github.dirtyredz.evileyetweaks.integration.dank.remote.DankContentsPayload::handle);
        PayloadRegistrar registrar = event.registrar(EvilEyeTweaks.MOD_ID).versioned(PROTOCOL_VERSION).optional();
        registrar.playToClient(PickupReceiptPayload.TYPE, PickupReceiptPayload.STREAM_CODEC, PickupReceiptPayload::handle);
        registrar.playToClient(FoodSnapshotPayload.TYPE, FoodSnapshotPayload.STREAM_CODEC, FoodSnapshotPayload::handle);
        registrar.playToClient(CosmeticArmorSnapshotPayload.TYPE, CosmeticArmorSnapshotPayload.STREAM_CODEC, CosmeticArmorSnapshotPayload::handle);
        registrar.playToServer(EquipmentOpenPayload.TYPE, EquipmentOpenPayload.STREAM_CODEC, EquipmentOpenPayload::handle);
        registrar.playToServer(EquipmentVisibilityPayload.TYPE, EquipmentVisibilityPayload.STREAM_CODEC, EquipmentVisibilityPayload::handle);
    }
}
