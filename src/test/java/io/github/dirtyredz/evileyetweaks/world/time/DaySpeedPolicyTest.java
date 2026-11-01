package io.github.dirtyredz.evileyetweaks.world.time;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hourglass's day/night definition and the boundary-split step. */
class DaySpeedPolicyTest {
    private static final double DAY = 0.5;
    private static final double NIGHT = 1.0;

    @Test
    void dayIsAfterDawnOrBeforeDuskNightIsInclusive() {
        assertTrue(DaySpeedPolicy.isDay(0));
        assertTrue(DaySpeedPolicy.isDay(12499.9));
        assertFalse(DaySpeedPolicy.isDay(12500));
        assertFalse(DaySpeedPolicy.isDay(23500));
        assertTrue(DaySpeedPolicy.isDay(23500.5));
        assertEquals(1000, DaySpeedPolicy.timeOfDay(49000), 1e-9);
        assertEquals(23000, DaySpeedPolicy.timeOfDay(-1000), 1e-9);
    }

    @Test
    void stepsUsePeriodSpeeds() {
        assertEquals(0.5, DaySpeedPolicy.step(1000, DAY, NIGHT), 1e-9);
        assertEquals(1.0, DaySpeedPolicy.step(13000, DAY, NIGHT), 1e-9);
        assertEquals(0.5, DaySpeedPolicy.step(23600, DAY, NIGHT), 1e-9);
    }

    @Test
    void crossingDuskSplitsTheTick() {
        // 0.25 of day time at day speed uses half the tick; the other half runs at night speed.
        assertEquals(0.75, DaySpeedPolicy.step(12499.75, DAY, NIGHT), 1e-9);
    }

    @Test
    void crossingDawnSplitsTheTick() {
        // 0.5 of night time at night speed uses half the tick; the other half runs at day speed.
        assertEquals(0.75, DaySpeedPolicy.step(23499.5, DAY, NIGHT), 1e-9);
    }

    @Test
    void stoppedClockAdvancesNothing() {
        assertEquals(0, DaySpeedPolicy.step(1000, 0, NIGHT), 1e-9);
    }

    @Test
    void halfSpeedDayLastsTwiceAsLong() {
        double t = 0;
        int ticks = 0;
        while (t < 12500) {
            t += DaySpeedPolicy.step(t, DAY, NIGHT);
            ticks++;
        }
        assertEquals(25000, ticks);
    }
}
