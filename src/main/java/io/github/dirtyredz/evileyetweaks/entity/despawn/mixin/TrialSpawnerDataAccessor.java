package io.github.dirtyredz.evileyetweaks.entity.despawn.mixin;

import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;
import java.util.UUID;

/** The trial spawner's own list of the mobs it still counts. */
@Mixin(TrialSpawnerData.class)
public interface TrialSpawnerDataAccessor {
    @Accessor("currentMobs")
    Set<UUID> evileye_tweaks$currentMobs();
}
