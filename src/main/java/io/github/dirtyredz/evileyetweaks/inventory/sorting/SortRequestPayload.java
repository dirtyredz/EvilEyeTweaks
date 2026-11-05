package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import java.util.List;
import java.util.ArrayList;

public record SortRequestPayload(int container, long token, boolean main, List<Integer> order) implements CustomPacketPayload {
    public static final Type<SortRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("evileye_tweaks", "sort_request_v1"));
    public static List<Integer> readIndices(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        if (size < 0 || size > io.github.dirtyredz.evileyetweaks.inventory.actions.StorageTopology.MAX_STORAGE_INDICES) throw new IllegalArgumentException("Invalid sort index count");
        var result = new ArrayList<Integer>(size);
        for (int i = 0; i < size; i++) result.add(buffer.readVarInt());
        return List.copyOf(result);
    }
    public static void writeIndices(RegistryFriendlyByteBuf buffer, List<Integer> indices) {
        if (indices.size() > io.github.dirtyredz.evileyetweaks.inventory.actions.StorageTopology.MAX_STORAGE_INDICES) throw new IllegalArgumentException("Invalid sort index count");
        buffer.writeVarInt(indices.size());
        for (int index : indices) buffer.writeVarInt(index);
    }
    public static final StreamCodec<RegistryFriendlyByteBuf, SortRequestPayload> STREAM_CODEC = StreamCodec.of(
        (b, v) -> { b.writeVarInt(v.container()); b.writeLong(v.token()); b.writeBoolean(v.main()); writeIndices(b, v.order()); },
        b -> new SortRequestPayload(b.readVarInt(), b.readLong(), b.readBoolean(), readIndices(b)));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(SortRequestPayload value, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                MenuSorting.sort(player, value.container(), value.token(), value.main(), value.order());
                SnapshotSessions.publish(player);
            }
        });
    }
}
