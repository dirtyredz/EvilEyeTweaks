package io.github.dirtyredz.evileyetweaks.config;

/**
 * Validated furnace switches. Which items count as forced fuel is data-driven
 * (the {@code fuelgoeshere:forced_fuels} item tag), not configuration.
 */
public record FurnaceSettings(boolean forceFuelRouting) {
    public static final FurnaceSettings DEFAULT = new FurnaceSettings(true);
}
