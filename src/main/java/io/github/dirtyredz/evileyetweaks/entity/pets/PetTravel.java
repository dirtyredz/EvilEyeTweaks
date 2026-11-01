package io.github.dirtyredz.evileyetweaks.entity.pets;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pets travel with their owner (Companion): through any portal or dimension change, out of the End,
 * and to the respawn point after death. Candidates are the player's owned, following pets loaded in the
 * dimension left behind (from {@link PetIndex}) plus animals on the player's lead near where the player
 * stood; never a sweep of all entities.
 */
public final class PetTravel {
    /** Leads break beyond ten blocks, so leashed animals are looked for within this of the player. */
    private static final double LEAD_REACH = 10.0;
    /** A pet already this close (squared) to the arrival point in the right dimension is left alone. */
    private static final double ALREADY_THERE_SQR = 256.0;

    private record Departure(ResourceKey<Level> from, Vec3 pos) {
    }

    private static final Map<UUID, Departure> DEPARTURES = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> DIED_IN = new HashMap<>();
    private static boolean traveling;

    private PetTravel() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EntityTravelToDimensionEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled()) {
                DEPARTURES.put(player.getUUID(), new Departure(player.level().dimension(), player.position()));
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, PetTravel::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> {
            if (event.getOriginal() instanceof ServerPlayer original) {
                DIED_IN.put(original.getUUID(), original.level().dimension());
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, PetTravel::onRespawn);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            DEPARTURES.remove(event.getEntity().getUUID());
            DIED_IN.remove(event.getEntity().getUUID());
        });
    }

    /** True while this class is moving pets, so the owner-nearby portal rule lets them through. */
    public static boolean isTraveling() {
        return traveling;
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Departure departure = DEPARTURES.remove(event.getEntity().getUUID());
        PetSettings settings = TweaksConfig.pets();
        if (!settings.portalTeleport() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel from = player.server.getLevel(event.getFrom());
        if (from != null) {
            Vec3 leftAt = departure != null && departure.from() == event.getFrom() ? departure.pos() : null;
            bring(player, from, player.serverLevel(), player.blockPosition(), leftAt, settings);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ResourceKey<Level> fromKey = DIED_IN.remove(event.getEntity().getUUID());
        PetSettings settings = TweaksConfig.pets();
        boolean enabled = event.isEndConquered() ? settings.portalTeleport() : settings.respawnTeleport();
        if (!enabled || fromKey == null || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel from = player.server.getLevel(fromKey);
        if (from != null) {
            bring(player, from, player.serverLevel(), player.blockPosition(), null, settings);
        }
    }

    /** Moves the player's travelling pets from {@code from} to near {@code target} in {@code to}. */
    static void bring(ServerPlayer player, ServerLevel from, ServerLevel to, BlockPos target, Vec3 leftAt, PetSettings settings) {
        if (player.isSpectator() || player.isDeadOrDying()) {
            return;
        }
        traveling = true;
        try {
            for (Mob pet : travellers(player, from, to, leftAt, settings)) {
                if (pet.level() == to && pet.distanceToSqr(Vec3.atCenterOf(target)) < ALREADY_THERE_SQR) {
                    continue;
                }
                pet.setPortalCooldown();
                Vec3 spot = PetTeleportSearch.find(pet, to, target, false, player).orElse(player.position());
                pet.changeDimension(new DimensionTransition(to, spot, Vec3.ZERO, pet.getYRot(), pet.getXRot(),
                        DimensionTransition.DO_NOTHING));
            }
        } finally {
            traveling = false;
        }
    }

    private static List<Mob> travellers(ServerPlayer player, ServerLevel from, ServerLevel to, Vec3 leftAt, PetSettings settings) {
        int cap = PetRules.portalCap(settings, from.getGameRules().getInt(GameRules.RULE_MAX_ENTITY_CRAMMING));
        Set<Mob> candidates = new LinkedHashSet<>(PetIndex.ownedBy(from, player.getUUID()));
        if (leftAt != null) {
            candidates.addAll(from.getEntitiesOfClass(Mob.class, new AABB(leftAt, leftAt).inflate(LEAD_REACH),
                    mob -> mob.isLeashed() && mob.getLeashHolder() == player));
        }
        List<Mob> chosen = new ArrayList<>();
        for (Mob mob : candidates) {
            if (chosen.size() >= cap) {
                break;
            }
            if (mob.isRemoved() || mob.isPassenger() || !mob.canChangeDimensions(from, to)) {
                continue;
            }
            boolean leashedToPlayer = mob.isLeashed() && mob.getLeashHolder() == player;
            boolean following = !mob.isLeashed() && mob instanceof OwnableEntity
                    && player.getUUID().equals(PetOwnership.ownerId(mob)) && PetOwnership.shouldFollow(player, mob, settings);
            if (leashedToPlayer || following) {
                chosen.add(mob);
            }
        }
        return chosen;
    }

}
