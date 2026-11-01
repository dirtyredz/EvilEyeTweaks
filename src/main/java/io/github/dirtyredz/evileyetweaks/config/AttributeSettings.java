package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Attribute range overrides, applied once at startup (AttributeFix replacement). Each entry is
 * {@code namespace:path=min,max}; the defaults are the five maxima AttributeFix 21.1.3 raises to one
 * million, with the vanilla minima.
 *
 * @param limits raw entries; {@code entity/attributes/AttributeLimit} parses and validates them
 */
public record AttributeSettings(List<String> limits) {
    public static final AttributeSettings DEFAULT = new AttributeSettings(List.of(
            "minecraft:generic.max_health=1,1000000",
            "minecraft:generic.armor=0,1000000",
            "minecraft:generic.armor_toughness=0,1000000",
            "minecraft:generic.attack_damage=0,1000000",
            "minecraft:generic.attack_knockback=0,1000000"));

    public AttributeSettings {
        limits = List.copyOf(limits);
    }

    /** The {@code [attributes]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.ConfigValue<List<? extends String>> limits;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("attributes");
            limits = builder
                    .comment("Attribute ranges, as namespace:path=min,max. Applied once at startup (restart to change).",
                            "Raising a limit never rewrites saved values; lowering one clamps values as vanilla would.")
                    .translation("evileye_tweaks.configuration.attributeLimits")
                    .gameRestart()
                    .defineListAllowEmpty("attributeLimits", DEFAULT.limits(), () -> "minecraft:generic.max_health=1,1000000",
                            value -> value instanceof String s && s.indexOf('=') > 0);
            builder.pop();
        }

        AttributeSettings read() {
            return new AttributeSettings(List.copyOf(limits.get()));
        }
    }
}
