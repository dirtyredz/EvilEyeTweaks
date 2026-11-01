package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Experience orb clumping (Clumps replacement): every nearby orb merges into one, whatever its value,
 * and a player absorbs a whole clump at once with no pick-up delay.
 */
public record ExperienceSettings(boolean clumpOrbs) {
    public static final ExperienceSettings DEFAULT = new ExperienceSettings(true);

    /** The {@code [experience]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue clumpOrbs;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("experience");
            clumpOrbs = builder
                    .comment("Merge nearby experience orbs of any value into one and let players absorb a whole clump",
                            "at once. Mending repairs per original orb value; the total experience is unchanged.")
                    .translation("evileye_tweaks.configuration.clumpOrbs")
                    .define("clumpOrbs", DEFAULT.clumpOrbs());
            builder.pop();
        }

        ExperienceSettings read() {
            return new ExperienceSettings(clumpOrbs.get());
        }
    }
}
