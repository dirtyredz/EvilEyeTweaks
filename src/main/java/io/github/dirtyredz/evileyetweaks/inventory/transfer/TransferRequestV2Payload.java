package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TransferRequestV2Payload(int container, long token, boolean toPlayer, TransferMode mode) implements CustomPacketPayload {
    public static final Type<TransferRequestV2Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "transfer_request_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransferRequestV2Payload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> { buffer.writeVarInt(value.container()); buffer.writeLong(value.token()); buffer.writeBoolean(value.toPlayer()); buffer.writeEnum(value.mode()); },
            buffer -> new TransferRequestV2Payload(buffer.readVarInt(), buffer.readLong(), buffer.readBoolean(), buffer.readEnum(TransferMode.class)));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(TransferRequestV2Payload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                MenuTransfers.execute(player, payload.container(), payload.token(), payload.toPlayer(), payload.mode());
                SnapshotSessions.publish(player);
            }
        });
    }
}
