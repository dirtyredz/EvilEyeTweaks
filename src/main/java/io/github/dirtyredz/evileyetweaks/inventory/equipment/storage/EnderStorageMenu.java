package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.inventory.actions.PlainStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccessProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Ender tab's menu: the source's accessible storage slots over its live backing (the player's own ender chest for
 * a Pouch, the shared owner/code chest for a Bag), then the 27 main and 9 hotbar slots. Names no EnderChests type:
 * the adapter supplies the {@link StorageSource}. On the client the backing is a plain container of the advertised
 * capacity.
 *
 * <p>Server rules: the source is re-validated before every click and broadcast (an invalid session takes no clicks and
 * closes through {@code stillValid}); the source slot is locked; nestable storage items (backpacks, pouches, bags)
 * never enter storage; the backing sees {@code startOpen}/{@code stopOpen} like any chest viewer.
 */
public class EnderStorageMenu extends AbstractContainerMenu implements EquipmentStorageMenuAccess, StorageAccessProvider {
    /** Largest accessible size any ender backing has (a fully upgraded bag shows six rows). */
    public static final int MAX_CAPACITY = 54;

    private final Player player;
    private final Container backing;
    private final StorageSource source;
    private final int capacity;
    private final int lockedInventorySlot;
    private final int session;

    /**
     * @param source null on the client
     */
    public EnderStorageMenu(MenuType<?> type, int containerId, Inventory inventory, Container backing, int capacity,
                            int lockedInventorySlot, int session, StorageSource source) {
        super(type, containerId);
        if (capacity < 1 || capacity > MAX_CAPACITY || capacity > backing.getContainerSize()) {
            throw new IllegalArgumentException("Ender storage capacity " + capacity + " out of range");
        }
        this.player = inventory.player;
        this.backing = backing;
        this.source = source;
        this.capacity = capacity;
        this.lockedInventorySlot = lockedInventorySlot;
        this.session = session;
        for (int i = 0; i < capacity; i++) {
            addSlot(new Slot(backing, i, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !StorageRules.nestable(stack) && super.mayPlace(stack);
                }
            });
        }
        for (int i = 0; i < StorageTransferPolicy.MAIN_SLOTS; i++) {
            addSlot(new SourceLockedSlot(inventory, StorageTransferPolicy.HOTBAR_SLOTS + i, lockedInventorySlot));
        }
        for (int i = 0; i < StorageTransferPolicy.HOTBAR_SLOTS; i++) {
            addSlot(new SourceLockedSlot(inventory, i, lockedInventorySlot));
        }
        if (source != null) {
            backing.startOpen(player);
        }
    }

    @Override
    public StorageKind storageKind() {
        return StorageKind.ENDER;
    }

    @Override
    public int storageSession() {
        return session;
    }

    @Override
    public int storageCapacity() {
        return capacity;
    }

    @Override
    public int lockedMenuSlot() {
        return StorageTransferPolicy.menuSlot(lockedInventorySlot, capacity);
    }

    public int lockedInventorySlot() {
        return lockedInventorySlot;
    }

    /** True on the client; on the server while the source still binds this session. */
    private boolean current() {
        return source == null || player instanceof ServerPlayer server && source.valid(server);
    }

    /**
     * Sort and transfer see the storage slots and the 27 main slots (the hotbar stays out, as on a chest) while the
     * source still binds this session; the locked source slot refuses pickup and placement, so the planners leave it.
     */
    @Override
    public StorageAccess storageAccess(ServerPlayer player) {
        if (player != this.player || !current()) {
            return null;
        }
        return new PlainStorageMenu(slots.subList(0, capacity), slots.subList(capacity, capacity + StorageTransferPolicy.MAIN_SLOTS));
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && player.isAlive() && current();
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (!current()) {
            return;
        }
        if (clickType == ClickType.SWAP && StorageTransferPolicy.refusesSwap(button, lockedInventorySlot)) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public void broadcastChanges() {
        if (!current()) {
            return;
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !current()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        boolean moved = false;
        for (StorageTransferPolicy.Range range : StorageTransferPolicy.destinations(index, capacity, StorageRules.nestable(moving))) {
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

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof SourceLockedSlot locked && locked.locked()) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (source != null) {
            backing.stopOpen(player);
        }
    }
}
