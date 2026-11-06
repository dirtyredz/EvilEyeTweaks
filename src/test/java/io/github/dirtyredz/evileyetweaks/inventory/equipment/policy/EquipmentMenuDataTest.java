package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The opening descriptor: lossless over the wire, hostile counts and indices refused. */
class EquipmentMenuDataTest {
    private static FriendlyByteBuf buffer() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    @Test
    void roundTrips() {
        EquipmentMenuData data = new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 42, List.of(
                new CurioSlotId("ring", 0, false),
                new CurioSlotId("ring", 0, true),
                new CurioSlotId("charm", 1024, false)));
        FriendlyByteBuf buf = buffer();
        data.write(buf);

        assertEquals(data, EquipmentMenuData.read(buf));
    }

    @Test
    void emptyCurioListRoundTrips() {
        EquipmentMenuData data = new EquipmentMenuData(EquipmentMenuData.PROTOCOL, -7, List.of());
        FriendlyByteBuf buf = buffer();
        data.write(buf);

        assertEquals(data, EquipmentMenuData.read(buf));
    }

    @Test
    void rejectsWrongProtocol() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(EquipmentMenuData.PROTOCOL + 1);
        buf.writeInt(1);
        buf.writeVarInt(0);
        assertThrows(DecoderException.class, () -> EquipmentMenuData.read(buf));
    }

    @Test
    void rejectsNegativeCount() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(EquipmentMenuData.PROTOCOL);
        buf.writeInt(1);
        buf.writeVarInt(-1);
        assertThrows(DecoderException.class, () -> EquipmentMenuData.read(buf));
    }

    @Test
    void rejectsCountAboveTheMaximum() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(EquipmentMenuData.PROTOCOL);
        buf.writeInt(1);
        buf.writeVarInt(EquipmentSlotLayout.MAX_CURIO_SLOTS + 1);
        assertThrows(DecoderException.class, () -> EquipmentMenuData.read(buf));
    }

    @Test
    void rejectsIndexAboveTheLimit() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(EquipmentMenuData.PROTOCOL);
        buf.writeInt(1);
        buf.writeVarInt(1);
        buf.writeUtf("ring", EquipmentMenuData.MAX_IDENTIFIER_LENGTH);
        buf.writeVarInt(1025);
        buf.writeBoolean(false);
        assertThrows(DecoderException.class, () -> EquipmentMenuData.read(buf));
    }

    @Test
    void constructorRejectsTooManyEntries() {
        List<CurioSlotId> tooMany = new ArrayList<>();
        for (int i = 0; i <= EquipmentSlotLayout.MAX_CURIO_SLOTS; i++) {
            tooMany.add(new CurioSlotId("ring", i, false));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 1, tooMany));
    }

    @Test
    void constructorAcceptsExactlyTheMaximum() {
        List<CurioSlotId> max = new ArrayList<>();
        for (int i = 0; i < EquipmentSlotLayout.MAX_CURIO_SLOTS; i++) {
            max.add(new CurioSlotId("ring", i % 1000, false));
        }
        assertEquals(EquipmentSlotLayout.MAX_CURIO_SLOTS,
                new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 1, max).curios().size());
    }
}
