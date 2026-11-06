package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client (storage-v1): the requested switch to {@code target} was refused, so the client clears its pending
 * tab. The reason, when there is one, reaches the player as an ordinary action-bar message.
 */
public record EquipmentStorageStatePayload(Target target) implements CustomPacketPayload {
    public static final Type<EquipmentStorageStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "equipment_storage_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentStorageStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeByte(payload.target().ordinal()),
            buf -> new EquipmentStorageStatePayload(Target.fromId(buf.readUnsignedByte())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipmentStorageStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientSinks.deliverStorageStatus(payload.target().token()));
    }
}
