package io.github.dirtyredz.evileyetweaks.entity.despawn;

/**
 * Per-mob despawn bookkeeping, added to {@link net.minecraft.world.entity.Mob} by
 * {@code mixin/MobDespawnMixin} and saved with the mob (see {@link DespawnRecord}).
 */
public interface DespawnState {
    DespawnRecord evileye_tweaks$despawn();

    /** Writes the mob's private persistence flag directly, bypassing the (guarded) setter. */
    void evileye_tweaks$forcePersistence(boolean persistent);
}
