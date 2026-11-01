package io.github.dirtyredz.evileyetweaks.entity;

import io.github.dirtyredz.evileyetweaks.config.AttributeSettings;
import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.entity.attributes.AttributeLimit;
import io.github.dirtyredz.evileyetweaks.entity.pets.PetRules;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure pet rules (Companion defaults) and attribute-limit parsing (AttributeFix defaults). */
class PetAndAttributeRulesTest {
    private static final PetSettings PETS = PetSettings.DEFAULT;

    @Test
    void injuredAtOrBelowTwentyPercent() {
        assertTrue(PetRules.isInjured(4, 20, 0.2));
        assertFalse(PetRules.isInjured(4.5f, 20, 0.2));
        assertFalse(PetRules.isInjured(20, 20, 1.0));
    }

    @Test
    void injuredPetsStartNothingAndDropMonsters() {
        assertTrue(PetRules.wantsToAttack(PETS, false, false, true));
        assertFalse(PetRules.wantsToAttack(PETS, true, false, false));
        assertFalse(PetRules.wantsToAttack(PETS, true, true, true));
        assertTrue(PetRules.wantsToAttack(PETS, true, true, false));
    }

    @Test
    void shoulderPetsLeaveOnlyOnTheConfiguredCauses() {
        assertFalse(PetRules.dismountThisTick(PETS, false, true, false, 0, false), "touching water keeps them");
        assertTrue(PetRules.dismountThisTick(PETS, false, true, true, 0, false), "head under water drops them");
        assertFalse(PetRules.dismountThisTick(PETS, false, false, false, 4.0f, false), "a 4-block fall keeps them");
        assertTrue(PetRules.dismountThisTick(PETS, false, false, false, 4.01f, false));
        assertFalse(PetRules.dismountThisTick(PETS, false, false, false, 0, true), "creative flight keeps them");
        assertTrue(PetRules.dismountThisTick(PETS, true, false, false, 0, false), "sleeping drops them");
        assertFalse(PetRules.dismountOnHit(PETS, 0.5f));
        assertTrue(PetRules.dismountOnHit(PETS, 0.6f));
    }

    @Test
    void teleportSpotsAvoidTheOwnersFront() {
        // Yaw 0 faces south (+z).
        assertTrue(PetRules.inFrontOf(0, 2, 0));
        assertFalse(PetRules.inFrontOf(0, -2, 0));
        assertFalse(PetRules.inFrontOf(2, 0, 0));
        // Yaw 90 faces west (-x).
        assertTrue(PetRules.inFrontOf(-2, 0, 90));
    }

    @Test
    void injuredTeleportCooldownIsThirtySeconds() {
        assertTrue(PetRules.injuredTeleportReady(Long.MIN_VALUE, 5));
        assertFalse(PetRules.injuredTeleportReady(100, 699));
        assertTrue(PetRules.injuredTeleportReady(100, 700));
        assertEquals(24, PetRules.portalCap(PETS, 24));
    }

    @Test
    void attributeDefaultsAreAttributeFixMaxima() {
        List<String> errors = new ArrayList<>();
        List<AttributeLimit> limits = AttributeLimit.parseAll(AttributeSettings.DEFAULT.limits(), errors);
        assertTrue(errors.isEmpty());
        assertEquals(5, limits.size());
        assertTrue(limits.stream().allMatch(l -> l.max() == 1_000_000));
        assertEquals(new AttributeLimit("minecraft:generic.max_health", 1, 1_000_000), limits.getFirst());
    }

    @Test
    void attributeEntriesAreValidated() {
        List<String> errors = new ArrayList<>();
        List<AttributeLimit> limits = AttributeLimit.parseAll(List.of("bad", "minecraft:x=5,1", "minecraft:y=0,10",
                "minecraft:y=0,20", "minecraft:z=a,b"), errors);
        assertEquals(List.of(new AttributeLimit("minecraft:y", 0, 20)), limits);
        assertEquals(3, errors.size());
        assertThrows(IllegalArgumentException.class, () -> AttributeLimit.parse("minecraft:x=1"));
    }
}
