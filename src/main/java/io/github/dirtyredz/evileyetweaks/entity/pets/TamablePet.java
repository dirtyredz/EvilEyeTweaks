package io.github.dirtyredz.evileyetweaks.entity.pets;

import net.minecraft.core.BlockPos;

/** Added to {@link net.minecraft.world.entity.TamableAnimal} by {@code mixin/TamableAnimalMixin}. */
public interface TamablePet {
    /** Game time of the last injured-pet teleport ({@link Long#MIN_VALUE} = never; not saved). */
    long evileye_tweaks$lastInjuredTeleport();

    void evileye_tweaks$setLastInjuredTeleport(long gameTime);

    /** The pet's own "teleport near this block" (vanilla's follow-failure teleport, or ours when enabled). */
    void evileye_tweaks$teleportNear(BlockPos pos);

    /** Vanilla's per-type answer: whether this pet may land in the open air next to its owner. */
    boolean evileye_tweaks$canFlyToOwner();
}
