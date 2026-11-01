package io.github.dirtyredz.evileyetweaks.config;

/**
 * Pick-up receipt switches.
 *
 * @param backpackReceipts tell the client about items another mod absorbed from an item entity during
 *                         pick-up (backpacks, Dank Storage pick-up modes); the vanilla take packet only
 *                         reports what reached the player inventory
 */
public record PickupSettings(boolean backpackReceipts) {
    public static final PickupSettings DEFAULT = new PickupSettings(true);
}
