package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The storage-v1 request: lossless, hostile values refused, IMC tokens stable. */
class EquipmentStorageRequestPayloadTest {
    private static FriendlyByteBuf buffer() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    @Test
    void roundTripsEveryTarget() {
        for (Target target : Target.values()) {
            EquipmentStorageRequestPayload payload = new EquipmentStorageRequestPayload(300, target);
            FriendlyByteBuf buf = buffer();
            payload.write(buf);
            assertEquals(payload, EquipmentStorageRequestPayload.read(buf));
            assertFalse(buf.isReadable());
        }
    }

    @Test
    void unknownTargetIsRefused() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(5);
        buf.writeByte(3);
        assertThrows(DecoderException.class, () -> EquipmentStorageRequestPayload.read(buf));
    }

    @Test
    void negativeContainerIdIsRefused() {
        FriendlyByteBuf buf = buffer();
        buf.writeVarInt(-1);
        buf.writeByte(0);
        assertThrows(DecoderException.class, () -> EquipmentStorageRequestPayload.read(buf));
    }

    @Test
    void tokensAreTheImcContract() {
        assertEquals("equipment", Target.EQUIPMENT.token());
        assertEquals("backpack", Target.BACKPACK.token());
        assertEquals("ender", Target.ENDER.token());
        assertEquals(Optional.of(Target.ENDER), Target.fromToken("ender"));
        assertEquals(Optional.empty(), Target.fromToken("ENDER"));
        assertEquals(Optional.empty(), Target.fromToken("chest"));
    }

    @Test
    void storageTargetsNameTheirKind() {
        assertNull(Target.EQUIPMENT.kind());
        assertEquals(StorageKind.BACKPACK, Target.BACKPACK.kind());
        assertEquals(StorageKind.ENDER, Target.ENDER.kind());
    }
}
