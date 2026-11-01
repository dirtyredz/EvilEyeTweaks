package io.github.dirtyredz.evileyetweaks.entity.pets;

import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The loaded ownable mobs of each server level, kept up to date as they join and leave, so finding a
 * player's pets never walks every entity in a dimension. Ownership is checked when asked (taming and
 * trading change it after joining).
 */
public final class PetIndex {
    private static final Map<ResourceKey<Level>, ReferenceLinkedOpenHashSet<Mob>> LOADED = new HashMap<>();

    private PetIndex() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> {
            if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob && mob instanceof OwnableEntity) {
                LOADED.computeIfAbsent(level.dimension(), key -> new ReferenceLinkedOpenHashSet<>()).add(mob);
            }
        });
        NeoForge.EVENT_BUS.addListener(EntityLeaveLevelEvent.class, event -> {
            if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob) {
                ReferenceLinkedOpenHashSet<Mob> mobs = LOADED.get(level.dimension());
                if (mobs != null) {
                    mobs.remove(mob);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, event -> {
            if (event.getLevel() instanceof ServerLevel level) {
                LOADED.remove(level.dimension());
            }
        });
    }

    /** Loaded mobs in {@code level} currently owned by {@code owner}, in the order they were loaded. */
    public static List<Mob> ownedBy(ServerLevel level, UUID owner) {
        ReferenceLinkedOpenHashSet<Mob> mobs = LOADED.get(level.dimension());
        List<Mob> owned = new ArrayList<>();
        if (mobs != null) {
            for (Mob mob : mobs) {
                if (!mob.isRemoved() && owner.equals(PetOwnership.ownerId(mob))) {
                    owned.add(mob);
                }
            }
        }
        return owned;
    }
}
