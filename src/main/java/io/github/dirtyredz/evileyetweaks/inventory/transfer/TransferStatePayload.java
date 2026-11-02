package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TransferStatePayload(int container, long token) implements CustomPacketPayload {
    public static final Type<TransferStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "transfer_state_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransferStatePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> { buffer.writeVarInt(value.container()); buffer.writeLong(value.token()); },
            buffer -> new TransferStatePayload(buffer.readVarInt(), buffer.readLong()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(TransferStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.dirtyredz.evileyetweaks.integration.client.TransferClientBridge.accept(payload));
    }
}
