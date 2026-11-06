package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

/**
 * What every embedded storage menu tells the panel, whatever storage mod backs it. Names no storage-mod type, so the
 * transitions, the description callback and the client bridge handle the native backpack menu and the ender menu alike.
 */
public interface EquipmentStorageMenuAccess {
    StorageKind storageKind();

    /** Random per-opening id carried in the opening data; the client checks descriptions against it. */
    int storageSession();

    /** Number of storage slots at the start of the menu (accessible slots only). */
    int storageCapacity();

    /** Menu index of the protected source item, or -1 when the source is not in the menu (worn, offhand, native lock). */
    int lockedMenuSlot();
}
