package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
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
public class EmbeddedBackpackMenu extends BackpackContainer {
    public EmbeddedBackpackMenu(int containerId, Player player, BackpackContext context) {
        super(containerId, player, context);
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

    @Override
    public MenuType<?> getType() {
        return EquipmentStorageMenus.TYPE.get();
    }
}
