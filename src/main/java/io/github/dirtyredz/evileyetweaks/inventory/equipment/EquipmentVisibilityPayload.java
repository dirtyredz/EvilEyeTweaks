package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Client to server: the visibility the player wants, for the equipment menu identified by container id and session.
 * Values are desired states, not toggles, so a repeated or late request cannot flip anything twice. The server
 * applies it only to its own open, current session and only to slots that menu contains and may toggle.
 */
public record EquipmentVisibilityPayload(int containerId, int session, int skinMask, List<Entry> entries)
        implements CustomPacketPayload {
    public static final int MAX_ENTRIES = EquipmentSlotLayout.MAX_CURIO_SLOTS;
    public static final Type<EquipmentVisibilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "equipment_visibility"));

    /** One functional curio slot's desired render flag. */
    public record Entry(String identifier, int index, boolean render) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(EquipmentMenuData.MAX_IDENTIFIER_LENGTH), Entry::identifier,
                ByteBufCodecs.VAR_INT, Entry::index,
                ByteBufCodecs.BOOL, Entry::render,
                Entry::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentVisibilityPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EquipmentVisibilityPayload::containerId,
            ByteBufCodecs.INT, EquipmentVisibilityPayload::session,
            ByteBufCodecs.VAR_INT, EquipmentVisibilityPayload::skinMask,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), EquipmentVisibilityPayload::entries,
            EquipmentVisibilityPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Reads the client mod's request document; empty when it is malformed or out of bounds. */
    public static Optional<EquipmentVisibilityPayload> fromTag(CompoundTag tag) {
        if (!tag.contains("Container", Tag.TAG_INT) || !tag.contains("Session", Tag.TAG_INT)) {
            return Optional.empty();
        }
        int mask = tag.getInt("SkinMask");
        if (mask < 0 || mask > 0xF) {
            return Optional.empty();
        }
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        if (list.size() > MAX_ENTRIES) {
            return Optional.empty();
        }
        List<Entry> entries = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            String id = e.getString("Id");
            if (id.isEmpty() || id.length() > EquipmentMenuData.MAX_IDENTIFIER_LENGTH || e.getInt("Index") < 0) {
                return Optional.empty();
            }
            entries.add(new Entry(id, e.getInt("Index"), e.getBoolean("Render")));
        }
        return Optional.of(new EquipmentVisibilityPayload(tag.getInt("Container"), tag.getInt("Session"), mask, entries));
    }

    public static void handle(EquipmentVisibilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                applyTo(player, payload);
            }
        });
    }

    /** Applies the request when it targets the player's open, current equipment session; false when refused. */
    public static boolean applyTo(ServerPlayer player, EquipmentVisibilityPayload payload) {
        if (payload.skinMask() < 0 || payload.skinMask() > 0xF || payload.entries().size() > MAX_ENTRIES) {
            return false;
        }
        if (player.containerMenu instanceof EquipmentMenu menu && menu.containerId == payload.containerId()
                && menu.session() == payload.session() && menu.stillValid(player)) {
            menu.applyVisibility(payload);
            return true;
        }
        return false;
    }
}
