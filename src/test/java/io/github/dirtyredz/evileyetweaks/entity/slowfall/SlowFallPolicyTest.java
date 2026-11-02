package io.github.dirtyredz.evileyetweaks.entity.slowfall;

import io.github.dirtyredz.evileyetweaks.config.MovementSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Slow Falling threshold rule and its setting. */
class SlowFallPolicyTest {
    @Test
    void walkingAndSmallDropsDoNotFloat() {
        assertFalse(SlowFallPolicy.engaged(0f, 3.0));
        assertFalse(SlowFallPolicy.engaged(1.0f, 3.0));
        assertFalse(SlowFallPolicy.engaged(2.99f, 3.0));
    }

    @Test
    void floatsOnlyPastTheThreshold() {
        assertFalse(SlowFallPolicy.engaged(3.0f, 3.0));
        assertTrue(SlowFallPolicy.engaged(3.01f, 3.0));
        assertTrue(SlowFallPolicy.engaged(40f, 3.0));
    }

    @Test
    void zeroThresholdIsVanilla() {
        assertTrue(SlowFallPolicy.engaged(0f, 0.0));
        assertTrue(SlowFallPolicy.engaged(0.5f, 0.0));
    }

    @Test
    void defaultIsThreeBlocksAndRangeIsChecked() {
        assertEquals(3.0, MovementSettings.DEFAULT.slowFallingMinDrop());
        assertThrows(IllegalArgumentException.class, () -> new MovementSettings(-0.1));
        assertThrows(IllegalArgumentException.class, () -> new MovementSettings(MovementSettings.MAX_MIN_DROP + 1));
        assertThrows(IllegalArgumentException.class, () -> new MovementSettings(Double.NaN));
    }
}
