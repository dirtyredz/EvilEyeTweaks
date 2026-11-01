package io.github.dirtyredz.evileyetweaks.entity.experience;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

/**
 * The orbs a clump stands for: original orb value to how many orbs of that value. Pure and mutable; one
 * instance per experience orb entity. Keeping the original values (instead of one total) is what lets
 * Mending repair per original orb, exactly as separate orbs would.
 */
public final class OrbValues {
    private final TreeMap<Integer, Integer> counts = new TreeMap<>();

    public static OrbValues of(int value, int count) {
        OrbValues values = new OrbValues();
        values.add(value, count);
        return values;
    }

    /** Adds {@code count} orbs worth {@code value} each; non-positive values or counts are ignored. */
    public void add(int value, int count) {
        if (value > 0 && count > 0) {
            counts.merge(value, count, OrbValues::saturatedAdd);
        }
    }

    /** Moves every orb of {@code other} into this clump; {@code other} is left empty. */
    public void absorb(OrbValues other) {
        if (other != this) {
            other.counts.forEach(this::add);
            other.counts.clear();
        }
    }

    /** Total experience, saturated at {@link Integer#MAX_VALUE}. */
    public int total() {
        long sum = 0;
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            sum += (long) e.getKey() * e.getValue();
        }
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    /** Number of original orbs. */
    public int orbCount() {
        long sum = 0;
        for (int count : counts.values()) {
            sum += count;
        }
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    public boolean isEmpty() {
        return counts.isEmpty();
    }

    /** Visits each (value, count) pair in ascending value order. */
    public void forEach(BiConsumer<Integer, Integer> action) {
        counts.forEach(action);
    }

    /** Flat {@code [value, count, value, count, ...]} form for saving. */
    public int[] encode() {
        int[] out = new int[counts.size() * 2];
        int i = 0;
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            out[i++] = e.getKey();
            out[i++] = e.getValue();
        }
        return out;
    }

    /** Reads {@link #encode()} output; malformed pairs (odd length, non-positive numbers) are skipped. */
    public static OrbValues decode(int[] data) {
        OrbValues values = new OrbValues();
        for (int i = 0; i + 1 < data.length; i += 2) {
            values.add(data[i], data[i + 1]);
        }
        return values;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OrbValues other && counts.equals(other.counts);
    }

    @Override
    public int hashCode() {
        return counts.hashCode();
    }

    @Override
    public String toString() {
        return counts.toString();
    }

    private static int saturatedAdd(int a, int b) {
        return (int) Math.min(Integer.MAX_VALUE, (long) a + b);
    }
}
