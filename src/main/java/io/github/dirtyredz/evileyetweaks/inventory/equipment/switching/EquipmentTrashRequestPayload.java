package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server (trash-v1, 0.13.0): open the panel's Trash Can in place of the open panel menu {@code containerId}.
 * A channel of its own, so the storage-v1 request keeps its three targets on the wire and a client can tell from the
 * negotiated channels whether this server embeds the trash (otherwise it falls back to {@code /trashcan}). The switch
 * runs through {@link EquipmentStorageTransitions} like any tab; a refusal answers with the storage-v1 state payload.
 */
public record EquipmentTrashRequestPayload(int containerId) implements CustomPacketPayload {
    public static final Type<EquipmentTrashRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "equipment_trash_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentTrashRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.containerId()), EquipmentTrashRequestPayload::read);

    static EquipmentTrashRequestPayload read(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        if (containerId < 0) {
            throw new DecoderException("Negative container id " + containerId);
        }
        return new EquipmentTrashRequestPayload(containerId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipmentTrashRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                EquipmentStorageTransitions.request(player, payload.containerId(), Target.TRASH);
            }
        });
    }
}
