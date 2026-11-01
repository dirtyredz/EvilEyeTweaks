package io.github.dirtyredz.evileyetweaks.entity.despawn;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;

/**
 * What a mob remembers for the despawn rules: which equipment slots hold something it picked up, and
 * whether it came from a monster spawner or a trial spawner (and which one, until released). Saved under
 * {@value #KEY} only when something is set; mobs that never picked anything up save nothing extra.
 * Reads Let Me Despawn/Almanac saves through {@link LegacyDespawnData}.
 */
public final class DespawnRecord {
    public static final String KEY = "evileye_tweaks:despawn";

    private int pickedSlots;
    private boolean fromSpawner;
    private boolean fromTrialSpawner;
    @Nullable
    private BlockPos trialSpawner;
    private boolean releasedByTrialSpawner;

    public boolean isPicked(EquipmentSlot slot) {
        return (pickedSlots & bit(slot)) != 0;
    }

    public void markPicked(EquipmentSlot slot) {
        pickedSlots |= bit(slot);
    }

    public void clearPicked(EquipmentSlot slot) {
        pickedSlots &= ~bit(slot);
    }

    public boolean hasPicked() {
        return pickedSlots != 0;
    }

    public int pickedSlots() {
        return pickedSlots;
    }

    public boolean fromSpawner() {
        return fromSpawner;
    }

    public void markFromSpawner() {
        fromSpawner = true;
    }

    public boolean fromTrialSpawner() {
        return fromTrialSpawner;
    }

    public void markFromTrialSpawner(@Nullable BlockPos spawner) {
        fromTrialSpawner = true;
        if (spawner != null) {
            trialSpawner = spawner.immutable();
        }
    }

    @Nullable
    public BlockPos trialSpawner() {
        return trialSpawner;
    }

    public boolean releasedByTrialSpawner() {
        return releasedByTrialSpawner;
    }

    public void releaseFromTrialSpawner() {
        releasedByTrialSpawner = true;
        trialSpawner = null;
    }

    public boolean isEmpty() {
        return pickedSlots == 0 && !fromSpawner && !fromTrialSpawner && trialSpawner == null && !releasedByTrialSpawner;
    }

    public void save(CompoundTag mobTag) {
        if (isEmpty()) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        if (pickedSlots != 0) {
            tag.putInt("picked_slots", pickedSlots);
        }
        if (fromSpawner) {
            tag.putBoolean("spawner", true);
        }
        if (fromTrialSpawner) {
            tag.putBoolean("trial_spawner", true);
        }
        if (trialSpawner != null) {
            tag.putLong("trial_spawner_pos", trialSpawner.asLong());
        }
        if (releasedByTrialSpawner) {
            tag.putBoolean("trial_released", true);
        }
        mobTag.put(KEY, tag);
    }

    /** Loads this mod's record, or a Let Me Despawn/Almanac one when the mob was saved by those mods. */
    public void load(CompoundTag mobTag) {
        if (mobTag.contains(KEY, Tag.TAG_COMPOUND)) {
            CompoundTag tag = mobTag.getCompound(KEY);
            pickedSlots = tag.getInt("picked_slots") & LegacyDespawnData.SLOT_MASK;
            fromSpawner = tag.getBoolean("spawner");
            fromTrialSpawner = tag.getBoolean("trial_spawner");
            trialSpawner = tag.contains("trial_spawner_pos", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("trial_spawner_pos")) : null;
            releasedByTrialSpawner = tag.getBoolean("trial_released");
        } else {
            LegacyDespawnData.read(mobTag, this);
        }
    }

    void loadLegacy(int slots, boolean spawner, boolean trial, @Nullable BlockPos trialPos, boolean released) {
        pickedSlots = slots & LegacyDespawnData.SLOT_MASK;
        fromSpawner = spawner;
        fromTrialSpawner = trial;
        trialSpawner = trialPos;
        releasedByTrialSpawner = released;
    }

    /** Bit per slot by enum ordinal, the same layout Almanac used, so its saves convert as they are. */
    private static int bit(EquipmentSlot slot) {
        return 1 << slot.ordinal();
    }
}
