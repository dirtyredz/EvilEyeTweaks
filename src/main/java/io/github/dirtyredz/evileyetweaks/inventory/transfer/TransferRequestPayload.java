package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TransferRequestPayload(int container, long token, boolean toPlayer) implements CustomPacketPayload {
    public static final Type<TransferRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "transfer_request_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransferRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> { buffer.writeVarInt(value.container()); buffer.writeLong(value.token()); buffer.writeBoolean(value.toPlayer()); },
            buffer -> new TransferRequestPayload(buffer.readVarInt(), buffer.readLong(), buffer.readBoolean()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(TransferRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                MenuTransfers.execute(player, payload.container(), payload.token(), payload.toPlayer());
                SnapshotSessions.publish(player);
            }
        });
    }
}
