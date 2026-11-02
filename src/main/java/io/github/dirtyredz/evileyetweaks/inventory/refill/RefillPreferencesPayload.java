package io.github.dirtyredz.evileyetweaks.inventory.refill;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Versioned two-boolean contract; no client stack, slot or item counts are accepted. */
public record RefillPreferencesPayload(boolean enabled, boolean suspended) implements CustomPacketPayload {
    public static final Type<RefillPreferencesPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "refill_preferences_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RefillPreferencesPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> { buffer.writeBoolean(value.enabled()); buffer.writeBoolean(value.suspended()); },
            buffer -> new RefillPreferencesPayload(buffer.readBoolean(), buffer.readBoolean()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RefillPreferencesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AutoRefill.preferences(player, payload.enabled(), payload.suspended());
            }
        });
    }
}
