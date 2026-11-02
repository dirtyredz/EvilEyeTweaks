package io.github.dirtyredz.evileyetweaks.inventory.refill;

import io.github.dirtyredz.evileyetweaks.inventory.refill.RefillPolicy.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RefillPolicyTest {
    private static Candidate<String> candidate(int slot, String item, String tool, int tier, long durability, long count) {
        return new Candidate<>(slot, item, tool, Set.of("pickaxe"), tier, durability, count, false);
    }

    @Test void consumptionUsesExactComponentsLargestStackThenInventoryOrderForBothHands() {
        var candidates = List.of(candidate(8, "named", "named", 0, 0, 64), candidate(9, "plain", "plain", 0, 0, 64),
                candidate(13, "named", "named", 0, 0, 32), candidate(11, "named", "named", 0, 0, 32), candidate(12, "named", "named", 0, 0, 16));
        for (Hand hand : List.of(Hand.SELECTED, Hand.OFFHAND)) {
            assertEquals(11, RefillPolicy.consumed(new Context(Cause.USE, hand, true, false, true, true, true, false), "named", candidates));
        }
    }

    @Test void rejectsEveryIneligibleContextAndNonemptyRemainders() {
        var candidates = List.of(candidate(9, "food", "food", 0, 0, 64));
        for (Cause cause : List.of(Cause.DROP, Cause.TRANSFER, Cause.CRAFT)) {
            assertEquals(-1, RefillPolicy.consumed(new Context(cause, Hand.SELECTED, true, false, true, true, true, false), "food", candidates));
        }
        for (Context context : List.of(new Context(Cause.USE, Hand.NONE, true, false, true, true, true, false),
                new Context(Cause.USE, Hand.SELECTED, false, false, true, true, true, false),
                new Context(Cause.USE, Hand.SELECTED, true, true, true, true, true, false),
                new Context(Cause.USE, Hand.SELECTED, true, false, false, true, true, false),
                new Context(Cause.USE, Hand.SELECTED, true, false, true, false, true, false),
                new Context(Cause.USE, Hand.SELECTED, true, false, true, true, false, false),
                new Context(Cause.USE, Hand.SELECTED, true, false, true, true, true, true))) {
            assertEquals(-1, RefillPolicy.consumed(context, "food", candidates));
        }
    }

    @Test void identicalToolWinsOverHigherTierFamilyFallback() {
        var held = candidate(0, "iron damaged", "iron named", 2, 10, 1);
        assertEquals(12, RefillPolicy.tool(held, List.of(candidate(9, "netherite", "netherite", 4, 2000, 1),
                candidate(12, "iron less damaged", "iron named", 2, 11, 1))));
    }

    @Test void familyFallbackPrefersTierThenDurabilityThenIndex() {
        var held = candidate(0, "iron damaged", "iron", 2, 10, 1);
        assertEquals(11, RefillPolicy.tool(held, List.of(candidate(9, "diamond", "diamond", 3, 1500, 1),
                candidate(13, "netherite", "netherite", 4, 50, 1), candidate(12, "netherite", "netherite", 4, 60, 1),
                candidate(11, "netherite", "netherite", 4, 60, 1))));
    }

    @Test void thresholdsAndExcludedStorage() {
        var held = candidate(0, "iron", "iron", 2, 10, 1);
        assertEquals(-1, RefillPolicy.tool(held, List.of(candidate(9, "iron", "iron", 2, 10, 1),
                candidate(8, "iron", "iron", 2, 250, 1), candidate(36, "iron", "iron", 2, 250, 1),
                candidate(40, "iron", "iron", 2, 250, 1))));
        var spare = List.of(candidate(9, "iron", "iron", 2, 11, 1));
        assertEquals(9, RefillPolicy.tool(held, spare));
        assertEquals(-1, RefillPolicy.tool(candidate(0, "iron", "iron", 2, 11, 1), spare));
        assertEquals(-1, RefillPolicy.tool(candidate(0, "iron", "iron", 2, 0, 1), spare));
    }

    @Test void otherKindsAndLoyaltyDoNotSwap() {
        var held = candidate(0, "iron", "iron", 2, 10, 1);
        assertEquals(-1, RefillPolicy.tool(held, List.of(new Candidate<>(9, "axe", "axe", Set.of("axe"), 4, 1000, 1, false),
                new Candidate<>(10, "loyal", "loyal", Set.of("pickaxe"), 4, 1000, 1, true))));
        assertEquals(-1, RefillPolicy.tool(new Candidate<>(0, "loyal", "loyal", Set.of("pickaxe"), 2, 10, 1, true),
                List.of(candidate(9, "iron", "iron", 2, 1000, 1))));
    }
}
