package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccessProvider;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;

/**
 * Sophisticated Backpacks' own menu, opened under the equipment panel's storage type. Everything except the type is
 * native: context, wrapper, slots (oversized stacks, upgrade slots, memorised/filter slots), synchronisation, the
 * client-data and transfer packets (which match on {@code StorageContainerMenuBase}/{@code ISyncedContainer}, never on
 * the menu type) and cleanup on close.
 *
 * <p>{@link BackpackContainer}'s constructor hard-codes Sophisticated's menu type into the private
 * {@code AbstractContainerMenu.menuType}; vanilla reads that field only through {@link #getType()} (open-screen
 * packets, NeoForge's advanced open payload) and a crash-report detail, so overriding it routes the client to the
 * equipment panel's screen without touching anything else.
 */
public class EmbeddedBackpackMenu extends BackpackContainer implements EquipmentStorageMenuAccess, StorageAccessProvider {
    private final int session;

    public EmbeddedBackpackMenu(int containerId, Player player, BackpackContext context, int session) {
        super(containerId, player, context);
        this.session = session;
    }

    /**
     * Bound to the exact source: Sophisticated's item context always answers {@code canInteractWith} with true and
     * only notices a swapped or removed backpack (or a changed slot count) at its next broadcast. The embedded tab
     * refuses every interaction as soon as the context no longer resolves to the wrapper this menu was built over.
     */
    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && !hasSomethingMessedWithStorage();
    }

    /** The action rail sorts and transfers here only while the menu still binds its backpack. */
    @Override
    public StorageAccess storageAccess(ServerPlayer player) {
        return player == this.player && stillValid(player) ? BackpackStorageAccess.of(this, player) : null;
    }

    @Override
    public MenuType<?> getType() {
        return EquipmentStorageMenus.TYPE.get();
    }

    /**
     * Server side the native settings menu replaces this one; when the player leaves it, Sophisticated reopens a
     * native backpack menu. {@link BackpackSettingsReturn} turns that reopening back into this tab.
     */
    @Override
    public void openSettings() {
        if (!isClientSide() && player instanceof ServerPlayer server) {
            BackpackSettingsReturn.expect(server);
        }
        super.openSettings();
    }

    @Override
    public StorageKind storageKind() {
        return StorageKind.BACKPACK;
    }

    @Override
    public int storageSession() {
        return session;
    }

    @Override
    public int storageCapacity() {
        return getNumberOfStorageInventorySlots();
    }

    /** Sophisticated protects the open backpack's own inventory slot natively. */
    @Override
    public int lockedMenuSlot() {
        return -1;
    }
}
