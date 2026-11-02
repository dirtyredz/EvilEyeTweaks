package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Arrays;
import java.util.Objects;

/**
 * The owned cosmetic-armour schema, version 1, stored in the player's persistent data under {@link #KEY}.
 * Stacks are kept as their saved compounds (the vanilla {@code ItemStack.save} form, components included), so this
 * class decodes and encodes the schema without a registry and the migration mod can write the same document.
 *
 * <pre>
 * evileye_tweaks:cosmetic_armor_v1: {
 *   Version: 1,
 *   Items: [ { Slot: 0..3 (feet, legs, chest, head), id, count, components... }, ... ],
 *   SkinMask: 0..15 (bit n = storage slot n shows skin),
 *   Receipt: { Format: "...", SourceHash: "sha-256 hex" }   (optional: proof of a completed import)
 *   Legacy: { ... }                                          (optional: opaque metadata kept from the import source)
 * }
 * </pre>
 *
 * Decoding is strict: anything malformed is rejected rather than read as empty, so a bad document is never
 * overwritten by an empty inventory.
 */
public record CosmeticArmorData(CompoundTag[] stacks, int skinMask, Receipt receipt, CompoundTag legacy) {
    public static final String KEY = "evileye_tweaks:cosmetic_armor_v1";
    public static final int VERSION = 1;
    public static final int SLOTS = 4;
    public static final CosmeticArmorData EMPTY = new CosmeticArmorData(new CompoundTag[SLOTS], 0, null, null);

    /** Proof that an import from {@code format} with source hash {@code sourceHash} completed. */
    public record Receipt(String format, String sourceHash) {
        public Receipt {
            Objects.requireNonNull(format, "format");
            Objects.requireNonNull(sourceHash, "sourceHash");
        }
    }

    /** A document that is present but cannot be read; it is reported and never overwritten. */
    public static final class InvalidDataException extends Exception {
        public InvalidDataException(String message) {
            super(message);
        }
    }

    public CosmeticArmorData {
        if (stacks.length != SLOTS) {
            throw new IllegalArgumentException("expected " + SLOTS + " slots, got " + stacks.length);
        }
        if (skinMask < 0 || skinMask > 0xF) {
            throw new IllegalArgumentException("skin mask out of range: " + skinMask);
        }
        stacks = stacks.clone();
    }

    /** A copy of the slot array (records would otherwise expose the internal one). */
    @Override
    public CompoundTag[] stacks() {
        return stacks.clone();
    }

    /** The saved stack compound in storage slot {@code slot}, or {@code null} when empty. */
    public CompoundTag stack(int slot) {
        CompoundTag tag = stacks[slot];
        return tag == null ? null : tag.copy();
    }

    public boolean skin(int slot) {
        return (skinMask & (1 << slot)) != 0;
    }

    /** No items, no skin flags and no receipt: an import may create the document. */
    public boolean unused() {
        return Arrays.stream(stacks).allMatch(Objects::isNull) && skinMask == 0 && receipt == null && legacy == null;
    }

    public boolean hasItems() {
        return Arrays.stream(stacks).anyMatch(Objects::nonNull);
    }

    public CosmeticArmorData withStack(int slot, CompoundTag stack) {
        CompoundTag[] next = stacks.clone();
        next[slot] = stack == null ? null : stack.copy();
        return new CosmeticArmorData(next, skinMask, receipt, legacy);
    }

    public CosmeticArmorData withSkinMask(int mask) {
        return new CosmeticArmorData(stacks, mask, receipt, legacy);
    }

    /** Reads the document under {@link #KEY}; {@link #EMPTY} when absent. */
    public static CosmeticArmorData read(CompoundTag persistentData) throws InvalidDataException {
        if (!persistentData.contains(KEY)) {
            return EMPTY;
        }
        if (!persistentData.contains(KEY, Tag.TAG_COMPOUND)) {
            throw new InvalidDataException(KEY + " is not a compound");
        }
        return decode(persistentData.getCompound(KEY));
    }

    public static CosmeticArmorData decode(CompoundTag root) throws InvalidDataException {
        if (!root.contains("Version", Tag.TAG_INT) || root.getInt("Version") != VERSION) {
            throw new InvalidDataException("unsupported version " + root.get("Version"));
        }
        CompoundTag[] stacks = new CompoundTag[SLOTS];
        if (root.contains("Items")) {
            if (!(root.get("Items") instanceof ListTag items)) {
                throw new InvalidDataException("Items is not a list");
            }
            if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
                throw new InvalidDataException("Items holds non-compound entries");
            }
            for (int i = 0; i < items.size(); i++) {
                CompoundTag entry = items.getCompound(i).copy();
                if (!entry.contains("Slot", Tag.TAG_INT)) {
                    throw new InvalidDataException("item " + i + " has no integer Slot");
                }
                int slot = entry.getInt("Slot");
                if (slot < 0 || slot >= SLOTS) {
                    throw new InvalidDataException("item " + i + " has slot " + slot + " out of range");
                }
                if (stacks[slot] != null) {
                    throw new InvalidDataException("duplicate slot " + slot);
                }
                entry.remove("Slot");
                if (!entry.contains("id", Tag.TAG_STRING)) {
                    throw new InvalidDataException("item " + i + " has no id");
                }
                stacks[slot] = entry;
            }
        }
        int mask = root.contains("SkinMask", Tag.TAG_INT) ? root.getInt("SkinMask") : 0;
        if (mask < 0 || mask > 0xF) {
            throw new InvalidDataException("skin mask out of range: " + mask);
        }
        Receipt receipt = null;
        if (root.contains("Receipt")) {
            if (!(root.get("Receipt") instanceof CompoundTag r)) {
                throw new InvalidDataException("receipt is not a compound");
            }
            if (!r.contains("Format", Tag.TAG_STRING) || !r.contains("SourceHash", Tag.TAG_STRING)) {
                throw new InvalidDataException("receipt is incomplete");
            }
            receipt = new Receipt(r.getString("Format"), r.getString("SourceHash"));
        }
        CompoundTag legacy = null;
        if (root.contains("Legacy")) {
            if (!(root.get("Legacy") instanceof CompoundTag l)) {
                throw new InvalidDataException("Legacy is not a compound");
            }
            legacy = l.copy();
        }
        return new CosmeticArmorData(stacks, mask, receipt, legacy);
    }

    public CompoundTag encode() {
        CompoundTag root = new CompoundTag();
        root.putInt("Version", VERSION);
        ListTag items = new ListTag();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (stacks[slot] != null) {
                CompoundTag entry = stacks[slot].copy();
                entry.putInt("Slot", slot);
                items.add(entry);
            }
        }
        root.put("Items", items);
        root.putInt("SkinMask", skinMask);
        if (receipt != null) {
            CompoundTag r = new CompoundTag();
            r.putString("Format", receipt.format());
            r.putString("SourceHash", receipt.sourceHash());
            root.put("Receipt", r);
        }
        if (legacy != null) {
            root.put("Legacy", legacy.copy());
        }
        return root;
    }

    /** Writes this document into the player's persistent data. */
    public void write(CompoundTag persistentData) {
        persistentData.put(KEY, encode());
    }
}
