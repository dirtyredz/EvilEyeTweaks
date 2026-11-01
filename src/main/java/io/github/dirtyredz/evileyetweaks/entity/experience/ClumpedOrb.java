package io.github.dirtyredz.evileyetweaks.entity.experience;

import net.minecraft.server.level.ServerPlayer;

/**
 * Added to {@link net.minecraft.world.entity.ExperienceOrb} by {@code mixin/ExperienceOrbMixin}. The orb's
 * vanilla {@code value} is kept equal to {@link OrbValues#total()} and its vanilla {@code count} at 1, so
 * code that only knows vanilla orbs sees the right total.
 */
public interface ClumpedOrb {
    OrbValues evileye_tweaks$values();

    /** Replaces the values and resynchronises the vanilla value/count fields. */
    void evileye_tweaks$setValues(OrbValues values);

    /** Vanilla's Mending repair for one orb of {@code value}; returns the experience left over. */
    int evileye_tweaks$repair(ServerPlayer player, int value);
}
