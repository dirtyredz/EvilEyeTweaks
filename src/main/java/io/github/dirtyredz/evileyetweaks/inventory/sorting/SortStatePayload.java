package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.List;

public record SortStatePayload(int container, long token, List<Integer> main, List<Integer> storage) implements CustomPacketPayload {
    public static final Type<SortStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("evileye_tweaks", "sort_state_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SortStatePayload> STREAM_CODEC = StreamCodec.of(
        (b, v) -> { b.writeVarInt(v.container()); b.writeLong(v.token()); SortRequestPayload.writeIndices(b, v.main()); SortRequestPayload.writeIndices(b, v.storage()); },
        b -> new SortStatePayload(b.readVarInt(), b.readLong(), SortRequestPayload.readIndices(b), SortRequestPayload.readIndices(b)));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(SortStatePayload value, IPayloadContext context) {
        context.enqueueWork(() -> io.github.dirtyredz.evileyetweaks.integration.client.SortClientBridge.accept(value));
    }
}
