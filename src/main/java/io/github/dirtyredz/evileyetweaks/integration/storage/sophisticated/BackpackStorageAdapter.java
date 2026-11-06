package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SophisticatedMenuProvider;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Sophisticated Backpacks discovery and opening for the embedded tab. Every Sophisticated type lives in this package;
 * callers reach it only through {@code StorageIntegrations} after the loader check.
 */
public final class BackpackStorageAdapter {
    private BackpackStorageAdapter() {
    }

    /**
     * The context of the backpack Sophisticated's own open key would open (the first one
     * {@code PlayerInventoryProvider.runOnBackpacks} meets, inventory and Curios back slot alike), or null.
     */
    public static BackpackContext.Item firstBackpack(ServerPlayer player) {
        AtomicReference<BackpackContext.Item> found = new AtomicReference<>();
        PlayerInventoryProvider.get().runOnBackpacks(player, (stack, handlerName, identifier, slot) -> {
            found.set(new BackpackContext.Item(handlerName, identifier, slot));
            return true;
        });
        return found.get();
    }

    /** Opens the embedded backpack menu over the first backpack; false when there is none or the menu did not open. */
    public static boolean open(ServerPlayer player) {
        BackpackContext.Item context = firstBackpack(player);
        return context != null && open(player, context);
    }

    /**
     * Opens the embedded menu over {@code context} the way Sophisticated opens its own: the same provider class
     * (without the client-side close on open, as its own open payload does) and the same context data, after the
     * storage header.
     */
    public static boolean open(ServerPlayer player, BackpackContext context) {
        player.openMenu(new SophisticatedMenuProvider((id, inventory, p) -> new EmbeddedBackpackMenu(id, p, context),
                context.getDisplayName(player), false), buf -> writeOpeningData(buf, player, context));
        return player.containerMenu instanceof EmbeddedBackpackMenu;
    }

    /** The opening data the client menu is built from: the storage header, then Sophisticated's own context data. */
    public static void writeOpeningData(RegistryFriendlyByteBuf buf, ServerPlayer player, BackpackContext context) {
        EquipmentStorageMenus.writeHeader(buf, StorageKind.BACKPACK);
        context.toBuffer(buf, player);
    }

    /** Client side: the embedded menu from the opening data that follows the storage header. */
    public static AbstractContainerMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new EmbeddedBackpackMenu(containerId, inventory.player, BackpackContext.fromBuffer(buf, inventory.player.level()));
    }
}
