package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

/** What an embedded storage menu shows. Written as one byte in the opening data; unknown values fail decoding. */
public enum StorageKind {
    BACKPACK, ENDER;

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
