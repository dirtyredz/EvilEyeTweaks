package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransferCodecTest {
    @Test void bothDirectionsAndModesRoundTripWithoutChangingLegacyWireFormat() {
        for (boolean toPlayer : new boolean[]{false, true}) {
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
            try {
                var legacy = new TransferRequestPayload(12, 123L, toPlayer);
                TransferRequestPayload.STREAM_CODEC.encode(buffer, legacy);
                assertEquals(10, buffer.readableBytes());
                assertEquals(legacy, TransferRequestPayload.STREAM_CODEC.decode(buffer));
                for (var mode : TransferMode.values()) {
                    var request = new TransferRequestV2Payload(12, 123L, toPlayer, mode);
                    TransferRequestV2Payload.STREAM_CODEC.encode(buffer, request);
                    assertEquals(request, TransferRequestV2Payload.STREAM_CODEC.decode(buffer));
                    assertFalse(buffer.isReadable());
                }
            } finally { buffer.release(); }
        }
    }

    @Test void unknownModeIsRejected() {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buffer.writeVarInt(12); buffer.writeLong(123L); buffer.writeBoolean(true); buffer.writeVarInt(99);
            assertThrows(IndexOutOfBoundsException.class, () -> TransferRequestV2Payload.STREAM_CODEC.decode(buffer));
        } finally { buffer.release(); }
    }
}
