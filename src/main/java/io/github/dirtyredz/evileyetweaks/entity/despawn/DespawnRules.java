package io.github.dirtyredz.evileyetweaks.entity.despawn;

import io.github.dirtyredz.evileyetweaks.config.DespawnSettings;

import java.util.Collection;

/** Pure despawn decisions (Let Me Despawn's rules); the game adapter supplies the facts. */
public final class DespawnRules {
    private DespawnRules() {
    }

    /**
     * Whether picking something up should make the mob persistent, as in vanilla: always with the
     * feature off, otherwise only for named mobs and the listed entity types.
     */
    public static boolean pickupMakesPersistent(DespawnSettings settings, String entityTypeId, boolean named) {
        return settings.pickupsKeepMobs() || named || settings.keepPickupPersistence().contains(entityTypeId);
    }

    /**
     * Whether a call that would make a spawner mob persistent is ignored. Name tags always win; trial
     * spawner mobs are checked before monster spawner mobs.
     */
    public static boolean ignorePersistenceRequest(DespawnSettings settings, boolean named, boolean fromTrialSpawner,
                                                   boolean fromSpawner) {
        if (named) {
            return false;
        }
        return (fromTrialSpawner && settings.trialSpawnerDespawn()) || (fromSpawner && settings.spawnerDespawn());
    }

    /** Whether one of the held, picked-up item ids keeps the mob from despawning. */
    public static boolean holdsPersistenceEnabler(DespawnSettings settings, Collection<String> pickedItemIds) {
        if (settings.persistenceEnablers().isEmpty()) {
            return false;
        }
        for (String id : pickedItemIds) {
            if (settings.persistenceEnablers().contains(id)) {
                return true;
            }
        }
        return false;
    }
}
