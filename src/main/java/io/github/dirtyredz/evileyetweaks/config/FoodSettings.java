package io.github.dirtyredz.evileyetweaks.config;

/**
 * Food snapshot switch.
 *
 * @param syncFoodSnapshots send the player's saturation and exhaustion to clients that understand them
 *                          (vanilla only syncs saturation when it reaches or leaves zero, and never
 *                          exhaustion)
 */
public record FoodSettings(boolean syncFoodSnapshots) {
    public static final FoodSettings DEFAULT = new FoodSettings(true);
}
