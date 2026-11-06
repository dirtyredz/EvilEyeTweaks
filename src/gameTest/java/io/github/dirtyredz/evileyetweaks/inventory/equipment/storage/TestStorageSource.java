package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/**
 * A storage source without any storage mod: an Ender Eye in an inventory slot stands for the pouch, and the backing is
 * any container (usually the player's vanilla ender inventory). Valid while the eye stays in that slot and the test has
 * not revoked it.
 */
public final class TestStorageSource implements StorageSource {
    private final Container backing;
    private final int lockedInventorySlot;
    boolean revoked;

    public TestStorageSource(Container backing, int lockedInventorySlot) {
        this.backing = backing;
        this.lockedInventorySlot = lockedInventorySlot;
    }

    @Override
    public boolean valid(ServerPlayer player) {
        return !revoked && (lockedInventorySlot < 0 || player.getInventory().getItem(lockedInventorySlot).is(Items.ENDER_EYE));
    }

    @Override
    public int lockedInventorySlot() {
        return lockedInventorySlot;
    }

    @Override
    public Container backing() {
        return backing;
    }

    @Override
    public int capacity() {
        return backing.getContainerSize();
    }

    /** A backing that counts viewers, to prove startOpen/stopOpen pairing. */
    public static final class CountingContainer extends SimpleContainer {
        public int opened;
        public int closed;

        public CountingContainer(int size) {
            super(size);
        }

        @Override
        public void startOpen(Player player) {
            opened++;
        }

        @Override
        public void stopOpen(Player player) {
            closed++;
        }
    }
}
