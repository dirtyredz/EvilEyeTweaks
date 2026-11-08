package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Server to client: the contents of every Dank Storage the receiving player carries. Optional channel. */
public record DankContentsPayload(List<Dank> danks) implements CustomPacketPayload {
    public static final int MAX_DANKS = 16;
    public static final int MAX_STACKS = 128;

    public static final Type<DankContentsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "dank_contents"));

    /** One Dank: its frequency id and its non-empty stacks (counts are the Dank's own, up to int range). */
    public record Dank(int frequency, List<ItemStack> stacks) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Dank> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Dank::frequency,
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_STACKS)), Dank::stacks,
                Dank::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, DankContentsPayload> STREAM_CODEC = StreamCodec.composite(
            Dank.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_DANKS)), DankContentsPayload::danks,
            DankContentsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Client side: replace the cached view. */
    public static void handle(DankContentsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Map<Integer, List<ItemStack>> next = new HashMap<>();
            for (Dank dank : payload.danks()) {
                next.put(dank.frequency(), List.copyOf(dank.stacks()));
            }
            RemoteDankContents.replace(next);
        });
    }
}
