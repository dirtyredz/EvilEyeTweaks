package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData.InvalidDataException;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData.Receipt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The owned cosmetic-armour document: strict decoding, lossless round trips, receipts survive item changes. */
class CosmeticArmorDataTest {
    private static CompoundTag stack(String id, int count, String name) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("count", count);
        if (name != null) {
            CompoundTag components = new CompoundTag();
            components.putString("minecraft:custom_name", name);
            tag.put("components", components);
        }
        return tag;
    }

    private static CompoundTag item(int slot, String id) {
        CompoundTag tag = stack(id, 1, null);
        tag.putInt("Slot", slot);
        return tag;
    }

    private static CompoundTag document(CompoundTag... items) {
        CompoundTag root = new CompoundTag();
        root.putInt("Version", 1);
        ListTag list = new ListTag();
        for (CompoundTag item : items) {
            list.add(item);
        }
        root.put("Items", list);
        return root;
    }

    @Test
    void absentKeyReadsAsEmpty() throws Exception {
        assertSame(CosmeticArmorData.EMPTY, CosmeticArmorData.read(new CompoundTag()));
    }

    @Test
    void roundTripPreservesEveryField() throws Exception {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("source", "cosmeticarmorreworked");
        legacy.putInt("n", 7);
        CosmeticArmorData data = new CosmeticArmorData(new CompoundTag[4], 0b1010,
                new Receipt("cosmeticarmorreworked", "abc123"), legacy)
                .withStack(0, stack("minecraft:diamond_boots", 1, "'x'"))
                .withStack(3, stack("minecraft:diamond_helmet", 1, "'x'"));

        CosmeticArmorData back = CosmeticArmorData.decode(data.encode());

        assertEquals(stack("minecraft:diamond_boots", 1, "'x'"), back.stack(0));
        assertNull(back.stack(1));
        assertNull(back.stack(2));
        assertEquals(stack("minecraft:diamond_helmet", 1, "'x'"), back.stack(3));
        assertEquals(0b1010, back.skinMask());
        assertEquals(new Receipt("cosmeticarmorreworked", "abc123"), back.receipt());
        assertEquals(legacy, back.legacy());
        assertEquals(data.encode(), back.encode());
    }

    @Test
    void nestedComponentsSurviveThroughPersistentData() throws Exception {
        CompoundTag persistent = new CompoundTag();
        CosmeticArmorData data = CosmeticArmorData.EMPTY.withStack(2, stack("minecraft:iron_chestplate", 1, "'x'"));
        data.write(persistent);

        CosmeticArmorData back = CosmeticArmorData.read(persistent);

        assertEquals("'x'", back.stack(2).getCompound("components").getString("minecraft:custom_name"));
        assertFalse(back.stack(2).contains("Slot"));
    }

    @Test
    void flagOnlyDocumentDecodes() throws Exception {
        CompoundTag root = new CompoundTag();
        root.putInt("Version", 1);
        root.putInt("SkinMask", 5);

        CosmeticArmorData data = CosmeticArmorData.decode(root);

        assertFalse(data.hasItems());
        assertEquals(5, data.skinMask());
        assertTrue(data.skin(0));
        assertFalse(data.skin(1));
        assertTrue(data.skin(2));
        assertFalse(data.unused());
    }

    @Test
    void rejectsWrongOrMissingVersion() {
        CompoundTag wrong = document();
        wrong.putInt("Version", 2);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(wrong));

        CompoundTag missing = document();
        missing.remove("Version");
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(missing));
    }

    @Test
    void rejectsItemsThatAreNotAList() {
        CompoundTag root = document();
        root.putString("Items", "nope");
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(root));
    }

    @Test
    void rejectsNonCompoundEntries() {
        CompoundTag root = document();
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("x"));
        root.put("Items", list);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(root));

        CompoundTag ints = document();
        ListTag intList = new ListTag();
        intList.add(IntTag.valueOf(1));
        ints.put("Items", intList);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(ints));
    }

    @Test
    void rejectsMissingSlot() {
        CompoundTag noSlot = stack("minecraft:stone", 1, null);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(document(noSlot)));
    }

    @Test
    void rejectsSlotsOutOfRange() {
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(document(item(-1, "minecraft:stone"))));
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(document(item(4, "minecraft:stone"))));
    }

    @Test
    void rejectsDuplicateSlot() {
        assertThrows(InvalidDataException.class,
                () -> CosmeticArmorData.decode(document(item(1, "minecraft:stone"), item(1, "minecraft:dirt"))));
    }

    @Test
    void rejectsEntryWithoutId() {
        CompoundTag noId = new CompoundTag();
        noId.putInt("Slot", 0);
        noId.putInt("count", 1);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(document(noId)));
    }

    @Test
    void rejectsSkinMaskOutOfRange() {
        CompoundTag high = document();
        high.putInt("SkinMask", 16);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(high));

        CompoundTag low = document();
        low.putInt("SkinMask", -1);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(low));
    }

    @Test
    void rejectsIncompleteReceipt() {
        CompoundTag root = document();
        CompoundTag receipt = new CompoundTag();
        receipt.putString("Format", "x");
        root.put("Receipt", receipt);
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.decode(root));
    }

    @Test
    void rejectsKeyThatIsNotACompound() {
        CompoundTag persistent = new CompoundTag();
        persistent.putString(CosmeticArmorData.KEY, "oops");
        assertThrows(InvalidDataException.class, () -> CosmeticArmorData.read(persistent));
    }

    @Test
    void unusedOnlyForEmptyLikeData() {
        assertTrue(CosmeticArmorData.EMPTY.unused());
        assertTrue(new CosmeticArmorData(new CompoundTag[4], 0, null, null).unused());
        assertFalse(CosmeticArmorData.EMPTY.withSkinMask(1).unused());
        assertFalse(CosmeticArmorData.EMPTY.withStack(0, stack("minecraft:stone", 1, null)).unused());
        assertFalse(new CosmeticArmorData(new CompoundTag[4], 0, new Receipt("f", "h"), null).unused());
        assertFalse(new CosmeticArmorData(new CompoundTag[4], 0, null, new CompoundTag()).unused());
    }

    @Test
    void receiptAndLegacySurviveOrdinaryChanges() {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("k", "v");
        CosmeticArmorData data = new CosmeticArmorData(new CompoundTag[4], 0, new Receipt("f", "h"), legacy);

        CosmeticArmorData changed = data.withStack(1, stack("minecraft:stone", 1, null)).withSkinMask(3)
                .withStack(1, null);

        assertEquals(new Receipt("f", "h"), changed.receipt());
        assertEquals(legacy, changed.legacy());
        assertEquals(3, changed.skinMask());
        assertNull(changed.stack(1));
    }

    @Test
    void stackReturnsACopy() {
        CosmeticArmorData data = CosmeticArmorData.EMPTY.withStack(0, stack("minecraft:stone", 1, null));
        CompoundTag copy = data.stack(0);
        assertNotNull(copy);
        copy.putString("id", "minecraft:dirt");
        assertEquals("minecraft:stone", data.stack(0).getString("id"));
    }

    @Test
    void withStackCopiesItsInput() {
        CompoundTag input = stack("minecraft:stone", 1, null);
        CosmeticArmorData data = CosmeticArmorData.EMPTY.withStack(0, input);
        input.putString("id", "minecraft:dirt");
        assertEquals("minecraft:stone", data.stack(0).getString("id"));
    }
}
