package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: open the equipment menu for the sender. Carries nothing; the server decides everything. */
public record EquipmentOpenPayload() implements CustomPacketPayload {
    public static final EquipmentOpenPayload INSTANCE = new EquipmentOpenPayload();
    public static final Type<EquipmentOpenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "equipment_open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentOpenPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipmentOpenPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                EquipmentMenus.open(player);
            }
        });
    }
}
