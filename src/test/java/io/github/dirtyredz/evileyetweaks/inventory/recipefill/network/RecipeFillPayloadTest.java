package io.github.dirtyredz.evileyetweaks.inventory.recipefill.network;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillOutcome;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeFillPayloadTest {
    private static RegistryFriendlyByteBuf buffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
    }

    private static RegistryFriendlyByteBuf written(Consumer<RegistryFriendlyByteBuf> writer) {
        RegistryFriendlyByteBuf buffer = buffer();
        writer.accept(buffer);
        return buffer;
    }

    @Test
    void requestRoundTripsIdAndMax() {
        var buffer = buffer();
        try {
            var request = new RecipeFillRequestPayload(7, 42L, ResourceLocation.withDefaultNamespace("crafting_table"), RecipeFillRequestPayload.MAX);
            RecipeFillRequestPayload.STREAM_CODEC.encode(buffer, request);
            assertEquals(request, RecipeFillRequestPayload.STREAM_CODEC.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test
    void requestRejectsZeroAmountBadIdAndOversizedId() {
        var zero = written(b -> { b.writeVarInt(7); b.writeLong(1); b.writeUtf("minecraft:stick"); b.writeVarInt(0); });
        var bad = written(b -> { b.writeVarInt(7); b.writeLong(1); b.writeUtf("Not A Valid:Id!"); b.writeVarInt(1); });
        var huge = written(b -> { b.writeVarInt(7); b.writeLong(1); b.writeUtf("minecraft:" + "a".repeat(400)); b.writeVarInt(1); });
        try {
            assertThrows(DecoderException.class, () -> RecipeFillRequestPayload.STREAM_CODEC.decode(zero));
            assertThrows(DecoderException.class, () -> RecipeFillRequestPayload.STREAM_CODEC.decode(bad));
            assertThrows(RuntimeException.class, () -> RecipeFillRequestPayload.STREAM_CODEC.decode(huge));
        } finally {
            zero.release();
            bad.release();
            huge.release();
        }
    }

    @Test
    void resultRoundTripsEveryOutcomeAndRejectsUnknown() {
        var buffer = buffer();
        try {
            for (RecipeFillOutcome outcome : RecipeFillOutcome.values()) {
                var result = new RecipeFillResultPayload(3, outcome);
                RecipeFillResultPayload.STREAM_CODEC.encode(buffer, result);
                assertEquals(result, RecipeFillResultPayload.STREAM_CODEC.decode(buffer));
            }
            buffer.writeVarInt(3);
            buffer.writeVarInt(RecipeFillOutcome.values().length);
            assertThrows(DecoderException.class, () -> RecipeFillResultPayload.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test
    void outcomeWireValuesAreStable() {
        assertEquals(List.of("filled", "missing", "no_space", "limit", "blocked", "stale", "unsupported"),
                java.util.Arrays.stream(RecipeFillOutcome.values()).map(RecipeFillOutcome::id).toList());
    }

    @Test
    void emptyStateRoundTripsAndOversizedStateIsRejected() {
        var buffer = buffer();
        try {
            var state = new RecipeFillStatePayload(5, 9L, true, List.of());
            RecipeFillStatePayload.STREAM_CODEC.encode(buffer, state);
            assertEquals(state, RecipeFillStatePayload.STREAM_CODEC.decode(buffer));
            buffer.writeVarInt(5);
            buffer.writeLong(9L);
            buffer.writeBoolean(true);
            buffer.writeVarInt(RecipeFillStatePayload.MAX_ENTRIES + 1);
            assertThrows(DecoderException.class, () -> RecipeFillStatePayload.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
        assertTrue(RecipeFillStatePayload.MAX_ENTRIES >= 120 + 27, "bounds hold a full backpack plus a Pouch");
    }
}
