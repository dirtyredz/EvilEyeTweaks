package io.github.dirtyredz.evileyetweaks.inventory.actions;

import net.minecraft.server.level.ServerPlayer;

/**
 * A menu that classifies its own storage for the inventory actions (sort, transfer): the equipment panel's embedded
 * storage tabs, whose slots are not plain vanilla slots. {@link StorageAccess#classify} asks a menu that implements
 * this before any generic classification; the menu answers only while its session is valid. This package names no
 * feature: menus opt in by implementing the interface.
 */
public interface StorageAccessProvider {
    /** The menu's storage and main-inventory slots for {@code player}, or null when actions must not run now. */
    StorageAccess storageAccess(ServerPlayer player);
}
