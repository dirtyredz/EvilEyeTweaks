package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Overworld day/night speed (Hourglass replacement). Day is time of day after 23500 or before 12500,
 * night is 12500 through 23500. A speed of 1 is vanilla.
 *
 * @param daySpeed      ticks of day time per server tick during the day
 * @param nightSpeed    ticks of day time per server tick during the night
 * @param weatherEffect when rain and thunder timers follow the time speed
 */
public record TimeSettings(double daySpeed, double nightSpeed, WeatherEffect weatherEffect) {
    public static final double MAX_SPEED = 24000.0;
    public static final TimeSettings DEFAULT = new TimeSettings(0.5, 1.0, WeatherEffect.SLEEPING);

    public TimeSettings {
        if (!(daySpeed >= 0 && daySpeed <= MAX_SPEED) || !(nightSpeed >= 0 && nightSpeed <= MAX_SPEED)) {
            throw new IllegalArgumentException("speed out of range: " + daySpeed + ", " + nightSpeed);
        }
    }

    /** True when both speeds are vanilla, so nothing needs to run. */
    public boolean isVanilla() {
        return daySpeed == 1.0 && nightSpeed == 1.0;
    }

    /** When weather timers are scaled with the time speed. */
    public enum WeatherEffect {
        NEVER, ALWAYS, SLEEPING
    }

    /** The {@code [time]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.DoubleValue daySpeed;
        private final ModConfigSpec.DoubleValue nightSpeed;
        private final ModConfigSpec.EnumValue<WeatherEffect> weatherEffect;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("time");
            daySpeed = builder
                    .comment("Overworld day speed (day = after 23500 or before 12500). 1.0 is vanilla, 0.5 is half speed.")
                    .translation("evileye_tweaks.configuration.daySpeed")
                    .defineInRange("daySpeed", DEFAULT.daySpeed(), 0.0, MAX_SPEED);
            nightSpeed = builder
                    .comment("Overworld night speed (night = 12500 through 23500). 1.0 is vanilla.")
                    .translation("evileye_tweaks.configuration.nightSpeed")
                    .defineInRange("nightSpeed", DEFAULT.nightSpeed(), 0.0, MAX_SPEED);
            weatherEffect = builder
                    .comment("Make rain and thunder pass at the time speed: NEVER, ALWAYS, or SLEEPING (only while a",
                            "player in the Overworld is in bed).")
                    .translation("evileye_tweaks.configuration.weatherEffect")
                    .defineEnum("weatherEffect", DEFAULT.weatherEffect());
            builder.pop();
        }

        TimeSettings read() {
            return new TimeSettings(daySpeed.get(), nightSpeed.get(), weatherEffect.get());
        }
    }
}
