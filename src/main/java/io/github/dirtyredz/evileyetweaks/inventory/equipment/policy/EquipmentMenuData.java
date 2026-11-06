package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * The opening descriptor sent with the menu: protocol version, a per-opening session id, and the ordered curio slot
 * identities that follow index 49. The client builds exactly these slots; it never guesses the order itself.
 */
public record EquipmentMenuData(int protocol, int session, List<CurioSlotId> curios) {
    public static final int PROTOCOL = 1;
    public static final int MAX_IDENTIFIER_LENGTH = 64;
    private static final int MAX_INDEX = 1024;

    public EquipmentMenuData {
        curios = List.copyOf(curios);
        if (curios.size() > EquipmentSlotLayout.MAX_CURIO_SLOTS) {
            throw new IllegalArgumentException("too many curio slots: " + curios.size());
        }
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(protocol);
        buf.writeInt(session);
        buf.writeVarInt(curios.size());
        for (CurioSlotId id : curios) {
            buf.writeUtf(id.identifier(), MAX_IDENTIFIER_LENGTH);
            buf.writeVarInt(id.index());
            buf.writeBoolean(id.cosmetic());
        }
    }

    public static EquipmentMenuData read(FriendlyByteBuf buf) {
        int protocol = buf.readVarInt();
        if (protocol != PROTOCOL) {
            throw new DecoderException("Unsupported equipment menu protocol " + protocol);
        }
        int session = buf.readInt();
        int count = buf.readVarInt();
        if (count < 0 || count > EquipmentSlotLayout.MAX_CURIO_SLOTS) {
            throw new DecoderException("Equipment menu carries " + count + " curio slots");
        }
        List<CurioSlotId> curios = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String identifier = buf.readUtf(MAX_IDENTIFIER_LENGTH);
            int index = buf.readVarInt();
            if (index < 0 || index > MAX_INDEX) {
                throw new DecoderException("Curio slot index out of range: " + index);
            }
            curios.add(new CurioSlotId(identifier, index, buf.readBoolean()));
        }
        return new EquipmentMenuData(protocol, session, curios);
    }
}
