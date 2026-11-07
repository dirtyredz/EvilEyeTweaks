package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

/**
 * What an embedded storage menu shows. Written as one byte in the opening data; unknown values fail decoding. TRASH
 * (0.13.0) is only ever opened for a client that asked for it over the trash channel, so older clients never read it.
 */
public enum StorageKind {
    BACKPACK, ENDER, TRASH;

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(ordinal());
    }

    public static StorageKind read(FriendlyByteBuf buf) {
        int id = buf.readUnsignedByte();
        StorageKind[] values = values();
        if (id >= values.length) {
            throw new DecoderException("Unknown storage kind " + id);
        }
        return values[id];
    }
}
