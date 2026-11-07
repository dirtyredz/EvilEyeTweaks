package io.github.dirtyredz.evileyetweaks.inventory.recipefill.network;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillOutcome;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what became of the fill request for {@code container}. */
public record RecipeFillResultPayload(int container, RecipeFillOutcome outcome) implements CustomPacketPayload {
    public static final Type<RecipeFillResultPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "recipe_fill_result_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeFillResultPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> {
                buffer.writeVarInt(value.container());
                buffer.writeVarInt(value.outcome().ordinal());
            },
            buffer -> {
                int container = buffer.readVarInt();
                int ordinal = buffer.readVarInt();
                RecipeFillOutcome[] values = RecipeFillOutcome.values();
                if (ordinal < 0 || ordinal >= values.length) throw new DecoderException("Unknown recipe fill outcome " + ordinal);
                return new RecipeFillResultPayload(container, values[ordinal]);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RecipeFillResultPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.dirtyredz.evileyetweaks.integration.client.RecipeFillClientBridge.accept(payload));
    }
}
