package io.github.dirtyredz.evileyetweaks.entity.pets;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;

/** Pure pet decisions (Companion's rules); the adapters supply the facts. */
public final class PetRules {
    /** Ticks between two injured-pet teleports to the owner. */
    public static final long INJURED_TELEPORT_COOLDOWN = 600;

    private PetRules() {
    }

    /** Injured: hurt, and at or below the configured share of maximum health. */
    public static boolean isInjured(float health, float maxHealth, double ratio) {
        return health < maxHealth && maxHealth > 0 && (double) health / maxHealth <= ratio;
    }

    /**
     * Whether a pet may attack. Only injured pets are held back (when configured): they start nothing
     * ({@code hasTarget} false) and drop monsters and iron golems, but may finish other fights.
     */
    public static boolean wantsToAttack(PetSettings settings, boolean injured, boolean hasTarget, boolean targetIsMonsterOrGolem) {
        if (!settings.injuredStopAttacking() || !injured) {
            return true;
        }
        return hasTarget && !targetIsMonsterOrGolem;
    }

    /** Whether shoulder pets leave on this player tick; checked in Companion's order. */
    public static boolean dismountThisTick(PetSettings settings, boolean sleepingOrInPowderSnow, boolean inWater,
                                           boolean underWater, float fallDistance, boolean flying) {
        return sleepingOrInPowderSnow
                || (settings.dismountInWater() && inWater)
                || (settings.dismountUnderWater() && underWater)
                || fallDistance > settings.dismountFallDistance()
                || (settings.dismountWhileFlying() && flying);
    }

    /** Whether one hit of {@code amount} makes shoulder pets leave. */
    public static boolean dismountOnHit(PetSettings settings, float amount) {
        return amount > settings.dismountDamageThreshold();
    }

    /**
     * Whether a teleport offset lies in front of the owner, whose body faces {@code bodyYawDegrees}
     * (Minecraft yaw: 0 = south, 90 = west). Spots in front are skipped so a pet lands behind or beside.
     */
    public static boolean inFrontOf(int dx, int dz, float bodyYawDegrees) {
        double yaw = Math.toRadians(bodyYawDegrees);
        double facingX = -Math.sin(yaw);
        double facingZ = Math.cos(yaw);
        return dx * facingX + dz * facingZ > 0;
    }

    /** Whether an injured-pet teleport is allowed now, given the last one (Long.MIN_VALUE = never). */
    public static boolean injuredTeleportReady(long lastTeleport, long gameTime) {
        if (lastTeleport == Long.MIN_VALUE) {
            return true;
        }
        long interval = gameTime - lastTeleport;
        return interval <= 0 || interval >= INJURED_TELEPORT_COOLDOWN;
    }

    /** Pets one portal trip may take: the setting, or the cramming rule when it is -1. */
    public static int portalCap(PetSettings settings, int maxEntityCramming) {
        return settings.portalMaxPets() < 0 ? maxEntityCramming : settings.portalMaxPets();
    }
}
