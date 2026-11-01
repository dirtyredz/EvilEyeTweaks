package io.github.dirtyredz.evileyetweaks.entity.experience;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Clump bookkeeping, its save format, the Clumps conversion and the Mending payout. */
class OrbValuesTest {
    @Test
    void mergingKeepsEveryOriginalOrbAndTheTotal() {
        OrbValues a = OrbValues.of(7, 2);
        OrbValues b = OrbValues.of(3, 1);
        b.add(7, 1);
        a.absorb(b);
        assertEquals(7 * 3 + 3, a.total());
        assertEquals(4, a.orbCount());
        assertTrue(b.isEmpty());
        a.add(0, 5);
        a.add(5, -1);
        assertEquals(24, a.total());
    }

    @Test
    void encodeDecodeRoundTripsAndSkipsJunk() {
        OrbValues values = OrbValues.of(37, 2);
        values.add(1, 9);
        assertArrayEquals(new int[]{1, 9, 37, 2}, values.encode());
        assertEquals(values, OrbValues.decode(values.encode()));
        assertEquals(OrbValues.of(5, 1), OrbValues.decode(new int[]{5, 1, -3, 2, 9}));
    }

    @Test
    void totalsSaturateInsteadOfOverflowing() {
        OrbValues values = OrbValues.of(Integer.MAX_VALUE, 3);
        assertEquals(Integer.MAX_VALUE, values.total());
    }

    @Test
    void clumpsSavesConvertExactly() {
        CompoundTag orb = new CompoundTag();
        orb.putShort("Value", (short) 13);
        orb.putInt("Count", 3);
        CompoundTag map = new CompoundTag();
        map.putInt("3", 2);
        map.putInt("7", 1);
        map.putInt("not-a-number", 4);
        orb.put(LegacyClumpsOrbData.KEY, map);
        OrbValues converted = LegacyClumpsOrbData.read(orb).orElseThrow();
        // Read as a vanilla orb this would have paid Value x Count = 39; the clump held 13.
        assertEquals(13, converted.total());
        assertEquals(3, converted.orbCount());
        assertTrue(LegacyClumpsOrbData.read(new CompoundTag()).isEmpty());
    }

    @Test
    void payoutOffersEachOrbToMendingUntilNothingIsLeftToRepair() {
        OrbValues values = OrbValues.of(2, 3);
        values.add(10, 2);
        int[] durability = {5};
        List<Integer> offered = new ArrayList<>();
        // Mending: 2 durability per experience point; returns the experience left over.
        long left = OrbPickup.payout(values, value -> {
            offered.add(value);
            if (durability[0] == 0) {
                return value;
            }
            int repaired = Math.min(durability[0], value * 2);
            durability[0] -= repaired;
            return value - (repaired + 1) / 2;
        });
        assertEquals(0, durability[0]);
        // 26 experience in all; 3 points went into the 5 durability.
        assertEquals(23, left);
        // Once a repair hands the whole value back, the remaining orbs are counted, not offered one by one.
        assertEquals(List.of(2, 2, 2), offered);
    }
}
