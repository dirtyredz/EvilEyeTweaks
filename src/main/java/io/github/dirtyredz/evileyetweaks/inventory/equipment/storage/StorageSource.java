package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/**
 * The item an embedded storage session was opened from, bound to its location and backing. Built by a storage-mod
 * adapter on the server; the menu re-checks it before every click and broadcast, so removing, swapping or relinking the
 * item, losing access, or a capacity change ends the session before its next mutation.
 */
public interface StorageSource {
    /** True while the same item is still at the same location, still grants access, over the same backing and size. */
    boolean valid(ServerPlayer player);

    /** Player inventory index of the source item (0..35, or 40 for the offhand), or -1 when worn elsewhere. */
    int lockedInventorySlot();

    /** The live container the source opens; never a copy. */
    Container backing();

    /** Accessible slots of {@link #backing()} at opening. */
    int capacity();
}
