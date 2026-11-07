package io.github.dirtyredz.evileyetweaks.inventory.recipefill.network;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: the fill token for the open crafting menu and what the player's carried storage holds, totalled
 * per item/component identity, so the client can show a recipe as fillable before the click. Token 0 means the open
 * menu is not one a fill supports. Bounded independently of sorting: at most {@link #MAX_ENTRIES} distinct entries and
 * about {@link #MAX_BYTES} encoded; anything beyond is dropped and {@code complete} is false (never silently).
 */
public record RecipeFillStatePayload(int container, long token, boolean complete, List<Entry> entries) implements CustomPacketPayload {
    public static final int MAX_ENTRIES = 512;
    public static final int MAX_BYTES = 256 * 1024;
    public static final Type<RecipeFillStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "recipe_fill_state_v1"));

    /** One distinct carried stack: a count-one prototype and the total count across every withdrawable slot. */
    public record Entry(ItemStack prototype, int count) {
        public Entry {
            if (prototype.isEmpty() || count < 1) throw new IllegalArgumentException("Empty availability entry");
            prototype = prototype.copyWithCount(1);
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeFillStatePayload> STREAM_CODEC = StreamCodec.of(
            RecipeFillStatePayload::write, RecipeFillStatePayload::read);

    public RecipeFillStatePayload {
        entries = List.copyOf(entries);
        if (entries.size() > MAX_ENTRIES) throw new IllegalArgumentException("Too many availability entries");
    }

    private static void write(RegistryFriendlyByteBuf buffer, RecipeFillStatePayload value) {
        buffer.writeVarInt(value.container());
        buffer.writeLong(value.token());
        buffer.writeBoolean(value.complete());
        buffer.writeVarInt(value.entries().size());
        for (Entry entry : value.entries()) {
            ItemStack.STREAM_CODEC.encode(buffer, entry.prototype());
            buffer.writeVarInt(entry.count());
        }
    }

    private static RecipeFillStatePayload read(RegistryFriendlyByteBuf buffer) {
        int container = buffer.readVarInt();
        long token = buffer.readLong();
        boolean complete = buffer.readBoolean();
        int size = buffer.readVarInt();
        if (size < 0 || size > MAX_ENTRIES) throw new DecoderException("Recipe fill availability has " + size + " entries");
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack prototype = ItemStack.STREAM_CODEC.decode(buffer);
            int count = buffer.readVarInt();
            if (count < 1) throw new DecoderException("Recipe fill availability count " + count);
            entries.add(new Entry(prototype, count));
        }
        return new RecipeFillStatePayload(container, token, complete, entries);
    }

    /** The payload for {@code entries}, cut down (and marked incomplete) to the entry and byte bounds. */
    public static RecipeFillStatePayload bounded(int container, long token, List<Entry> entries, RegistryAccess registries) {
        List<Entry> kept = new ArrayList<>();
        boolean complete = true;
        RegistryFriendlyByteBuf probe = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            for (Entry entry : entries) {
                if (kept.size() == MAX_ENTRIES) { complete = false; break; }
                int mark = probe.writerIndex();
                ItemStack.STREAM_CODEC.encode(probe, entry.prototype());
                probe.writeVarInt(entry.count());
                if (probe.writerIndex() > MAX_BYTES) { probe.writerIndex(mark); complete = false; break; }
                kept.add(entry);
            }
        } finally {
            probe.release();
        }
        return new RecipeFillStatePayload(container, token, complete, kept);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RecipeFillStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.dirtyredz.evileyetweaks.integration.client.RecipeFillClientBridge.accept(payload));
    }
}
