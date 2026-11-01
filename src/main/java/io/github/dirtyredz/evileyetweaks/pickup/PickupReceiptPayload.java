package io.github.dirtyredz.evileyetweaks.pickup;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: {@code stack} (its count is the amount) was picked up into something other than the player inventory. */
public record PickupReceiptPayload(ItemStack stack) implements CustomPacketPayload {
    public static final Type<PickupReceiptPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "pickup_receipt"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PickupReceiptPayload> STREAM_CODEC =
            ItemStack.STREAM_CODEC.map(PickupReceiptPayload::new, PickupReceiptPayload::stack);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Client side: hand a copy to whichever client mod registered a receipt sink. */
    public static void handle(PickupReceiptPayload payload, IPayloadContext context) {
        ItemStack copy = payload.stack().copy();
        context.enqueueWork(() -> ClientSinks.deliverPickup(copy));
    }
}
