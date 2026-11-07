package io.github.dirtyredz.evileyetweaks.inventory.recipefill.network;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillOutcome;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillService;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: fill the open crafting grid with {@code recipe}. Carries no items, slots, counts or result: the
 * server resolves the recipe and plans everything itself. {@code amount} is the batches to add ({@link #MAX} = as many
 * as fit). The token authorizes exactly one attempt.
 */
public record RecipeFillRequestPayload(int container, long token, ResourceLocation recipe, int amount) implements CustomPacketPayload {
    public static final int MAX = Integer.MAX_VALUE;
    /** Longest recipe id accepted on the wire. */
    public static final int MAX_ID_LENGTH = 256;
    public static final Type<RecipeFillRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "recipe_fill_request_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeFillRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> {
                buffer.writeVarInt(value.container());
                buffer.writeLong(value.token());
                buffer.writeUtf(value.recipe().toString(), MAX_ID_LENGTH);
                buffer.writeVarInt(value.amount());
            },
            buffer -> {
                int container = buffer.readVarInt();
                long token = buffer.readLong();
                ResourceLocation recipe = ResourceLocation.tryParse(buffer.readUtf(MAX_ID_LENGTH));
                if (recipe == null) throw new DecoderException("Invalid recipe id");
                int amount = buffer.readVarInt();
                if (amount < 1) throw new DecoderException("Recipe fill amount " + amount);
                return new RecipeFillRequestPayload(container, token, recipe, amount);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RecipeFillRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            RecipeFillOutcome outcome = RecipeFillService.execute(player, payload.container(), payload.token(), payload.recipe(), payload.amount());
            if (player.connection != null && player.connection.hasChannel(RecipeFillResultPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, new RecipeFillResultPayload(payload.container(), outcome));
            }
            RecipeFillSessions.publish(player, true);
        });
    }
}
