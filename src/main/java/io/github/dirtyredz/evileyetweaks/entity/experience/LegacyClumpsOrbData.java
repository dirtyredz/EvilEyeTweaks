package io.github.dirtyredz.evileyetweaks.entity.experience;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Optional;

/**
 * Conversion of experience orbs saved by Clumps 19.0.0.1 ({@code clumpedMap}: a compound of orb value,
 * as a decimal string key, to orb count). Clumps saved the clump's total as the vanilla {@code Value}
 * (a short, so totals above 32767 were truncated) and the orb count as {@code Count}; read as a vanilla
 * orb that would pay out {@code Value x Count}. The map is the only exact record, so it wins.
 *
 * <p>Read-only: the orb is saved again in this mod's own format and {@code clumpedMap} is not written.
 */
public final class LegacyClumpsOrbData {
    public static final String KEY = "clumpedMap";

    private LegacyClumpsOrbData() {
    }

    /** The orb's values from a Clumps save, or empty when the tag has none (or none that parse). */
    public static Optional<OrbValues> read(CompoundTag orbTag) {
        if (!orbTag.contains(KEY, Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        CompoundTag map = orbTag.getCompound(KEY);
        OrbValues values = new OrbValues();
        for (String key : map.getAllKeys()) {
            try {
                values.add(Integer.parseInt(key.strip()), map.getInt(key));
            } catch (NumberFormatException ignored) {
                // A key Clumps never wrote; skip it rather than lose the rest of the orb.
            }
        }
        return values.isEmpty() ? Optional.empty() : Optional.of(values);
    }
}
