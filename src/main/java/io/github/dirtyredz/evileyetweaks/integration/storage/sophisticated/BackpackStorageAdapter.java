package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentMenuHandoff;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Sophisticated Backpacks discovery and opening for the embedded tab. Every Sophisticated type lives in this package;
 * callers reach it only through {@code StorageIntegrations} after the loader check.
 */
public final class BackpackStorageAdapter {
    private BackpackStorageAdapter() {
    }

    public static boolean isBackpack(ItemStack stack) {
        return stack.getItem() instanceof BackpackItem;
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

    /** The opening of the first backpack, or null when the player carries none. Opening never moves the cursor. */
    public static BooleanSupplier prepare(ServerPlayer player) {
        BackpackContext.Item context = firstBackpack(player);
        return context == null ? null : () -> open(player, context);
    }

    /** Opens the embedded backpack menu over the first backpack; false when there is none or the menu did not open. */
    public static boolean open(ServerPlayer player) {
        BooleanSupplier opening = prepare(player);
        return opening != null && opening.getAsBoolean();
    }

    /**
     * Opens the embedded menu over {@code context} the way Sophisticated opens its own: the same context data after the
     * storage header, and no client-side close on open (as its own open payload does), so switching tabs never closes
     * the screen first.
     */
    public static boolean open(ServerPlayer player, BackpackContext context) {
        int session = player.getRandom().nextInt();
        player.openMenu(EquipmentMenuHandoff.seamless((id, inventory, p) -> new EmbeddedBackpackMenu(id, p, context, session),
                context.getDisplayName(player)), buf -> writeOpeningData(buf, player, context, session));
        return player.containerMenu instanceof EmbeddedBackpackMenu;
    }

    /** The opening data the client menu is built from: the storage header, then Sophisticated's own context data. */
    public static void writeOpeningData(RegistryFriendlyByteBuf buf, ServerPlayer player, BackpackContext context, int session) {
        EquipmentStorageMenus.writeHeader(buf, StorageKind.BACKPACK, session);
        context.toBuffer(buf, player);
    }

    /** Client side: the embedded menu from the opening data that follows the storage header. */
    public static AbstractContainerMenu fromNetwork(int containerId, Inventory inventory, int session, RegistryFriendlyByteBuf buf) {
        return new EmbeddedBackpackMenu(containerId, inventory.player, BackpackContext.fromBuffer(buf, inventory.player.level()), session);
    }
}
