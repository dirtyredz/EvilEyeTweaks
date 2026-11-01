package io.github.dirtyredz.evileyetweaks.food;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the receiving player's saturation and exhaustion. */
public record FoodSnapshotPayload(float saturation, float exhaustion) implements CustomPacketPayload {
    public static final Type<FoodSnapshotPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "food_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FoodSnapshotPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FoodSnapshotPayload::saturation,
            ByteBufCodecs.FLOAT, FoodSnapshotPayload::exhaustion,
            FoodSnapshotPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Client side: publish to whichever client mod registered a food sink; client food data is never written. */
    public static void handle(FoodSnapshotPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientSinks.deliverFood(payload.saturation(), payload.exhaustion()));
    }
}
