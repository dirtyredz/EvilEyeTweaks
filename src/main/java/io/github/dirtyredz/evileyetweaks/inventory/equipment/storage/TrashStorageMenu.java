package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.inventory.actions.PlainStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccessProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The panel's Trash Can (0.13.0): {@value #CAPACITY} disposal slots over a fresh container made for this opening, then
 * the 27 main and 9 hotbar slots, the same order as the Ender tab so the client lays it out alike. Anything left in the
 * disposal slots is destroyed when the menu closes, whether the player closes the panel or switches to another tab;
 * the cursor is the player's own and leaves with them (the transitions hand it to the next menu, a plain close returns
 * it to the inventory). The disposal slots are never a sort or transfer target (the rail never moves items into a
 * store that deletes them); the player's main inventory still sorts here.
 */
public class TrashStorageMenu extends AbstractContainerMenu implements EquipmentStorageMenuAccess, StorageAccessProvider {
    /** Four rows, as Evil Eye Essentials' {@code /trashcan}. */
    public static final int CAPACITY = 36;

    private final Player player;
    private final Container disposal;
    private final int session;

    public TrashStorageMenu(MenuType<?> type, int containerId, Inventory inventory, int session) {
        super(type, containerId);
        this.player = inventory.player;
        this.disposal = new SimpleContainer(CAPACITY);
        this.session = session;
        for (int i = 0; i < CAPACITY; i++) {
            addSlot(new Slot(disposal, i, 0, 0));
        }
        for (int i = 0; i < StorageTransferPolicy.MAIN_SLOTS; i++) {
            addSlot(new Slot(inventory, StorageTransferPolicy.HOTBAR_SLOTS + i, 0, 0));
        }
        for (int i = 0; i < StorageTransferPolicy.HOTBAR_SLOTS; i++) {
            addSlot(new Slot(inventory, i, 0, 0));
        }
    }

    @Override
    public StorageKind storageKind() {
        return StorageKind.TRASH;
    }

    @Override
    public int storageSession() {
        return session;
    }

    @Override
    public int storageCapacity() {
        return CAPACITY;
    }

    @Override
    public int lockedMenuSlot() {
        return -1;
    }

    /** Main inventory only: the disposal slots never take part in sort or transfer. */
    @Override
    public StorageAccess storageAccess(ServerPlayer player) {
        return player == this.player && stillValid(player) ? PlainStorageMenu.mainOnly(this, player) : null;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && player.isAlive();
    }

    /** Disposal to the player (main, then hotbar); player to disposal. Vanilla's chest routing, the Ender tab's ranges. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        boolean moved = false;
        for (StorageTransferPolicy.Range range : StorageTransferPolicy.destinations(index, CAPACITY, false)) {
            if (moveItemStackTo(moving, range.start(), range.end(), false)) {
                moved = true;
            }
            if (moving.isEmpty()) {
                break;
            }
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, original);
        } else {
            slot.setChanged();
        }
        if (moving.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, moving);
        return original;
    }

    /** Closing (or switching away) disposes of whatever is left; vanilla's own cleanup returns the cursor first. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        disposal.clearContent();
    }
}
