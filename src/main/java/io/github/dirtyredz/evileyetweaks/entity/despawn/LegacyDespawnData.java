package io.github.dirtyredz.evileyetweaks.entity.despawn;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Conversion of the despawn bookkeeping Let Me Despawn 1.26.10.2 and Almanac 1.26.10.3 wrote on mobs:
 * {@code almanac_picked_slots} (int, bit per equipment-slot ordinal), {@code letmedespawn_spawner},
 * {@code letmedespawn_trial_spawner}, {@code letmedespawn_trial_released} (booleans) and
 * {@code letmedespawn_trial_spawner_pos} (long). Read-only; the mob is saved again in
 * {@link DespawnRecord}'s format, so the old keys disappear on its next save.
 */
public final class LegacyDespawnData {
    static final String PICKED_SLOTS = "almanac_picked_slots";
    static final String SPAWNER = "letmedespawn_spawner";
    static final String TRIAL_SPAWNER = "letmedespawn_trial_spawner";
    static final String TRIAL_SPAWNER_POS = "letmedespawn_trial_spawner_pos";
    static final String TRIAL_RELEASED = "letmedespawn_trial_released";
    /** Almanac masked a loaded value to the low byte (there are fewer than eight slots). */
    static final int SLOT_MASK = 0xFF;

    private LegacyDespawnData() {
    }

    /** True when the tag carries any of the old keys. */
    public static boolean present(CompoundTag mobTag) {
        return mobTag.contains(PICKED_SLOTS) || mobTag.contains(SPAWNER) || mobTag.contains(TRIAL_SPAWNER)
                || mobTag.contains(TRIAL_SPAWNER_POS) || mobTag.contains(TRIAL_RELEASED);
    }

    static void read(CompoundTag mobTag, DespawnRecord into) {
        if (!present(mobTag)) {
            return;
        }
        BlockPos pos = mobTag.contains(TRIAL_SPAWNER_POS, Tag.TAG_LONG) ? BlockPos.of(mobTag.getLong(TRIAL_SPAWNER_POS)) : null;
        into.loadLegacy(mobTag.getInt(PICKED_SLOTS), mobTag.getBoolean(SPAWNER), mobTag.getBoolean(TRIAL_SPAWNER), pos,
                mobTag.getBoolean(TRIAL_RELEASED));
    }
}
