package io.github.dirtyredz.evileyetweaks.doors;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Press/release, duplicate notifications, rapid repeats, multiple sources, dimensions and unload. */
class RedstoneTransitionTrackerTest {
    private static final long POS = 42L;

    @Test
    void eachTransitionPropagatesOnce() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        assertTrue(tracker.transition("overworld", POS, true));
        assertFalse(tracker.transition("overworld", POS, true), "duplicate on-notification");
        assertTrue(tracker.transition("overworld", POS, false));
        assertFalse(tracker.transition("overworld", POS, false), "duplicate off-notification");
        assertEquals(0, tracker.size("overworld"));
    }

    @Test
    void offWithoutAnEarlierOnDoesNothing() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        assertFalse(tracker.transition("overworld", POS, false));
    }

    @Test
    void rapidRepeatsAlternateCleanly() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        for (int i = 0; i < 5; i++) {
            assertTrue(tracker.transition("overworld", POS, true));
            assertTrue(tracker.transition("overworld", POS, false));
        }
    }

    @Test
    void equalCoordinatesInDifferentDimensionsAreSeparate() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        assertTrue(tracker.transition("overworld", POS, true));
        assertTrue(tracker.transition("the_nether", POS, true));
        assertTrue(tracker.transition("the_nether", POS, false));
        assertEquals(1, tracker.size("overworld"));
        assertTrue(tracker.transition("overworld", POS, false));
    }

    @Test
    void multipleSourcesAreTrackedIndependently() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        assertTrue(tracker.transition("overworld", 1L, true));
        assertTrue(tracker.transition("overworld", 2L, true));
        assertTrue(tracker.transition("overworld", 1L, false));
        assertEquals(1, tracker.size("overworld"));
    }

    @Test
    void levelUnloadAndForgetDropState() {
        RedstoneTransitionTracker<String> tracker = new RedstoneTransitionTracker<>();
        tracker.transition("overworld", POS, true);
        tracker.clear("overworld");
        assertEquals(0, tracker.size("overworld"));
        assertFalse(tracker.transition("overworld", POS, false));
        tracker.transition("overworld", POS, true);
        assertTrue(tracker.forget("overworld", POS));
        assertFalse(tracker.forget("overworld", POS));
    }
}
