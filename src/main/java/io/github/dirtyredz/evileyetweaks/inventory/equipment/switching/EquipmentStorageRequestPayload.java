package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Locale;
import java.util.Optional;

/**
 * Client to server (storage-v1): switch the open panel menu {@code containerId} to {@code target}. Carries only the
 * menu id and a target token; the server resolves the source, its contents and the slot layout itself.
 */
public record EquipmentStorageRequestPayload(int containerId, Target target) implements CustomPacketPayload {
    public static final Type<EquipmentStorageRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "equipment_storage_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentStorageRequestPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> payload.write(buf), EquipmentStorageRequestPayload::read);

    /**
     * A panel destination backed by its own server menu. Written as one byte; the lower-case name is the IMC token.
     * {@code TRASH} (0.13.0) is requested only over the separate trash channel ({@link EquipmentTrashRequestPayload}),
     * so a client never sends it to a server that cannot read it; refusals of it go back only to clients that asked.
     */
    public enum Target {
        EQUIPMENT, BACKPACK, ENDER, TRASH;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Optional<Target> fromToken(String token) {
            for (Target target : values()) {
                if (target.token().equals(token)) {
                    return Optional.of(target);
                }
            }
            return Optional.empty();
        }

        public static Target fromId(int id) {
            Target[] values = values();
            if (id < 0 || id >= values.length) {
                throw new DecoderException("Unknown equipment storage target " + id);
            }
            return values[id];
        }

        /** The storage kind of a storage target; null for the equipment menu. */
        public StorageKind kind() {
            return switch (this) {
                case EQUIPMENT -> null;
                case BACKPACK -> StorageKind.BACKPACK;
                case ENDER -> StorageKind.ENDER;
                case TRASH -> StorageKind.TRASH;
            };
        }
    }

    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeByte(target.ordinal());
    }

    static EquipmentStorageRequestPayload read(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        if (containerId < 0) {
            throw new DecoderException("Negative container id " + containerId);
        }
        return new EquipmentStorageRequestPayload(containerId, Target.fromId(buf.readUnsignedByte()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipmentStorageRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                EquipmentStorageTransitions.request(player, payload.containerId(), payload.target());
            }
        });
    }
}
