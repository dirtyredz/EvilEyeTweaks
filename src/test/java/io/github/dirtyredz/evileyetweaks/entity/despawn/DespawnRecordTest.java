package io.github.dirtyredz.evileyetweaks.entity.despawn;

import io.github.dirtyredz.evileyetweaks.config.DespawnSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Despawn bookkeeping: own save format, the Let Me Despawn/Almanac conversion and the pure rules. */
class DespawnRecordTest {
    @Test
    void emptyRecordSavesNothing() {
        CompoundTag tag = new CompoundTag();
        new DespawnRecord().save(tag);
        assertTrue(tag.isEmpty());
    }

    @Test
    void recordRoundTrips() {
        DespawnRecord record = new DespawnRecord();
        record.markPicked(EquipmentSlot.HEAD);
        record.markPicked(EquipmentSlot.MAINHAND);
        record.markFromTrialSpawner(new BlockPos(1, 2, 3));
        CompoundTag tag = new CompoundTag();
        record.save(tag);
        DespawnRecord loaded = new DespawnRecord();
        loaded.load(tag);
        assertTrue(loaded.isPicked(EquipmentSlot.HEAD) && loaded.isPicked(EquipmentSlot.MAINHAND));
        assertFalse(loaded.isPicked(EquipmentSlot.FEET));
        assertTrue(loaded.fromTrialSpawner());
        assertEquals(new BlockPos(1, 2, 3), loaded.trialSpawner());
        loaded.releaseFromTrialSpawner();
        assertTrue(loaded.releasedByTrialSpawner());
        assertNull(loaded.trialSpawner());
    }

    @Test
    void letMeDespawnSavesConvert() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("almanac_picked_slots", (1 << EquipmentSlot.OFFHAND.ordinal()) | 0x100);
        tag.putBoolean("letmedespawn_spawner", true);
        tag.putBoolean("letmedespawn_trial_spawner", true);
        tag.putLong("letmedespawn_trial_spawner_pos", new BlockPos(-5, 40, 9).asLong());
        assertTrue(LegacyDespawnData.present(tag));
        DespawnRecord record = new DespawnRecord();
        record.load(tag);
        assertTrue(record.isPicked(EquipmentSlot.OFFHAND));
        assertEquals(1 << EquipmentSlot.OFFHAND.ordinal(), record.pickedSlots());
        assertTrue(record.fromSpawner() && record.fromTrialSpawner());
        assertEquals(new BlockPos(-5, 40, 9), record.trialSpawner());
        CompoundTag saved = new CompoundTag();
        record.save(saved);
        assertFalse(LegacyDespawnData.present(saved));
        assertTrue(saved.contains(DespawnRecord.KEY));
    }

    @Test
    void pickupPersistenceRules() {
        DespawnSettings settings = DespawnSettings.DEFAULT;
        assertFalse(DespawnRules.pickupMakesPersistent(settings, "minecraft:zombie", false));
        assertTrue(DespawnRules.pickupMakesPersistent(settings, "minecraft:zombie", true));
        assertTrue(DespawnRules.pickupMakesPersistent(settings, "corpse:corpse", false));
        DespawnSettings vanilla = new DespawnSettings(true, Set.of(), Set.of(), true, true);
        assertTrue(DespawnRules.pickupMakesPersistent(vanilla, "minecraft:zombie", false));
    }

    @Test
    void spawnerPersistenceRequestsAreIgnoredUnlessNamed() {
        DespawnSettings settings = DespawnSettings.DEFAULT;
        assertTrue(DespawnRules.ignorePersistenceRequest(settings, false, false, true));
        assertTrue(DespawnRules.ignorePersistenceRequest(settings, false, true, false));
        assertFalse(DespawnRules.ignorePersistenceRequest(settings, true, true, true));
        assertFalse(DespawnRules.ignorePersistenceRequest(settings, false, false, false));
        DespawnSettings off = new DespawnSettings(false, Set.of(), Set.of(), false, false);
        assertFalse(DespawnRules.ignorePersistenceRequest(off, false, true, true));
    }

    @Test
    void persistenceEnablers() {
        assertFalse(DespawnRules.holdsPersistenceEnabler(DespawnSettings.DEFAULT, List.of("minecraft:diamond")));
        DespawnSettings settings = new DespawnSettings(false, Set.of(), Set.of("minecraft:diamond"), true, true);
        assertTrue(DespawnRules.holdsPersistenceEnabler(settings, List.of("minecraft:stick", "minecraft:diamond")));
        assertFalse(DespawnRules.holdsPersistenceEnabler(settings, List.of("minecraft:stick")));
    }
}
