package io.github.dirtyredz.evileyetweaks.entity.experience;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

import java.util.function.IntUnaryOperator;

/**
 * A player absorbing a whole clump in one touch (Clumps' pick-up): no pick-up delay, one pick-up
 * animation, each original orb offered to Mending in turn, the rest given as experience.
 */
public final class OrbPickup {
    private OrbPickup() {
    }

    /** Absorbs the clump unless a {@link PlayerXpEvent.PickupXp} listener cancels the pick-up. */
    public static void absorb(ExperienceOrb orb, ServerPlayer player) {
        if (NeoForge.EVENT_BUS.post(new PlayerXpEvent.PickupXp(player, orb)).isCanceled()) {
            return;
        }
        ClumpedOrb clump = (ClumpedOrb) orb;
        player.takeXpDelay = 0;
        player.take(orb, 1);
        long left = payout(clump.evileye_tweaks$values(), value -> clump.evileye_tweaks$repair(player, value));
        if (left > 0) {
            player.giveExperiencePoints((int) Math.min(Integer.MAX_VALUE, left));
        }
        orb.discard();
    }

    /**
     * Offers each original orb to {@code repair} (vanilla Mending: returns the experience left after
     * repairing) and returns the experience left in total. Once a repair hands back the whole value, no
     * damaged Mending item is left, so the remaining orbs are counted without being offered again: the
     * same result as offering each, in time proportional to the number of distinct values.
     */
    public static long payout(OrbValues values, IntUnaryOperator repair) {
        long[] left = {0};
        boolean[] nothingToRepair = {false};
        values.forEach((value, count) -> {
            for (int i = 0; i < count; i++) {
                if (nothingToRepair[0]) {
                    left[0] += (long) value * (count - i);
                    return;
                }
                int rest = repair.applyAsInt(value);
                left[0] += rest;
                if (rest == value) {
                    nothingToRepair[0] = true;
                }
            }
        });
        return left[0];
    }
}
