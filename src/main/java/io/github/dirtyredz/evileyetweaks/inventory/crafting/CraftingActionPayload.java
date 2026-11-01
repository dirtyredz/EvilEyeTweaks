package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: perform {@code action} in the open menu {@code containerId}, at menu slot {@code slot}
 * (the hovered slot for compression, the result slot for stack crafting, otherwise ignored). The server
 * validates everything; a stale or invalid request does nothing.
 */
public record CraftingActionPayload(int containerId, String action, int slot) implements CustomPacketPayload {
    public static final Type<CraftingActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "crafting_action"));
    public static final StreamCodec<FriendlyByteBuf, CraftingActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CraftingActionPayload::containerId,
            ByteBufCodecs.stringUtf8(32), CraftingActionPayload::action,
            ByteBufCodecs.VAR_INT, CraftingActionPayload::slot,
            CraftingActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CraftingActionPayload payload, IPayloadContext context) {
        CraftingAction action = CraftingAction.byId(payload.action());
        if (action != null && context.player() instanceof ServerPlayer player) {
            context.enqueueWork(() -> CraftingActions.perform(player, payload.containerId(), action, payload.slot()));
        }
    }
}
