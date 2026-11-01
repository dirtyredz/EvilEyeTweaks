package io.github.dirtyredz.evileyetweaks.entity.pets;

import net.minecraft.world.entity.Mob;

/** Added to {@link net.minecraft.world.entity.ai.goal.target.TargetGoal}: the mob that owns the goal. */
public interface PetTargetGoal {
    Mob evileye_tweaks$mob();
}
