package io.github.dirtyredz.evileyetweaks.world.time;

/**
 * Pure day/night speed arithmetic. Day is a time of day after {@link #DAY_START} or before
 * {@link #NIGHT_START}; night is {@code NIGHT_START} through {@code DAY_START} inclusive (Hourglass's
 * definition). A step that crosses a boundary is split so each part runs at its own speed.
 */
public final class DaySpeedPolicy {
    public static final double TICKS_PER_DAY = 24000.0;
    /** Middle of dusk: night starts here. */
    public static final double NIGHT_START = 12500.0;
    /** Middle of dawn: day starts after this. */
    public static final double DAY_START = 23500.0;

    private DaySpeedPolicy() {
    }

    /** Time of day in [0, 24000) for any absolute day time, negative values included. */
    public static double timeOfDay(double dayTime) {
        double tod = dayTime % TICKS_PER_DAY;
        return tod < 0 ? tod + TICKS_PER_DAY : tod;
    }

    public static boolean isDay(double timeOfDay) {
        return timeOfDay > DAY_START || timeOfDay < NIGHT_START;
    }

    public static double speedAt(double timeOfDay, double daySpeed, double nightSpeed) {
        return isDay(timeOfDay) ? daySpeed : nightSpeed;
    }

    /**
     * Day time to advance this tick from {@code timeOfDay}. Within one period this is that period's speed;
     * when the step would cross dusk or dawn, the part before the boundary runs at the old speed and the
     * remaining share of the tick at the new one.
     */
    public static double step(double timeOfDay, double daySpeed, double nightSpeed) {
        double speed = speedAt(timeOfDay, daySpeed, nightSpeed);
        if (speed <= 0) {
            return 0;
        }
        double end = timeOfDay + speed;
        for (double boundary : new double[]{NIGHT_START, DAY_START}) {
            if (timeOfDay < boundary && end > boundary) {
                double partial = boundary - timeOfDay;
                double after = speedAt(timeOfDay(end), daySpeed, nightSpeed);
                return partial + after * (1.0 - partial / speed);
            }
        }
        return speed;
    }
}
