package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageRules;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenuHandoff;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.BooleanSupplier;

/**
 * Switches the panel between the equipment menu and a storage tab. Each switch opens a fresh server menu: the request
 * must name the menu that is open now (and that menu must be a panel menu), the target is resolved and pre-validated
 * before anything closes, the cursor moves exactly once through {@link EquipmentMenuHandoff}, and the old menu's
 * normal cleanup (the 2x2 grid returning to the inventory) still runs. A refusal leaves the open menu untouched; a
 * failure after the old menu closed closes the client screen too. Either way the client hears about it.
 */
public final class EquipmentStorageTransitions {
    private EquipmentStorageTransitions() {
    }

    /** Applies one client request; a refused request sends {@link EquipmentStorageStatePayload}. Returns true on success. */
    public static boolean request(ServerPlayer player, int containerId, Target target) {
        AbstractContainerMenu current = player.containerMenu;
        if (current.containerId != containerId || !panelMenu(current) || !player.isAlive() || player.isSpectator()) {
            reject(player, target, null);
            return false;
        }
        if (showing(current, target)) {
            return true;
        }
        boolean opened;
        if (target == Target.EQUIPMENT) {
            opened = EquipmentMenus.open(player);
        } else {
            BooleanSupplier opening = StorageRules.prepare(player, target.kind());
            if (opening == null) {
                reject(player, target, "evileye_tweaks.equipment_storage.missing." + target.token());
                return false;
            }
            opened = switchTo(player, opening);
        }
        if (!opened) {
            if (player.containerMenu == player.inventoryMenu) {
                // The old menu closed without telling the client (seamless opening): close its screen now.
                player.closeContainer();
            }
            reject(player, target, "evileye_tweaks.equipment_storage.refused");
        }
        return opened;
    }

    /** Runs a pre-validated storage opening, moving the cursor from the open menu to the new one exactly once. */
    static boolean switchTo(ServerPlayer player, BooleanSupplier opening) {
        ItemStack carried = EquipmentMenuHandoff.takeCarried(player);
        boolean opened = opening.getAsBoolean();
        EquipmentMenuHandoff.deliver(player, carried, opened);
        return opened;
    }

    /** True for the menus the panel shows: the equipment menu and every embedded storage menu. */
    public static boolean panelMenu(AbstractContainerMenu menu) {
        return menu instanceof EquipmentMenu || menu instanceof EquipmentStorageMenuAccess;
    }

    private static boolean showing(AbstractContainerMenu menu, Target target) {
        return target == Target.EQUIPMENT ? menu instanceof EquipmentMenu
                : menu instanceof EquipmentStorageMenuAccess storage && storage.storageKind() == target.kind();
    }

    private static void reject(ServerPlayer player, Target target, String reason) {
        if (reason != null) {
            player.displayClientMessage(Component.translatable(reason), true);
        }
        if (!(player instanceof FakePlayer) && player.connection != null && player.connection.hasChannel(EquipmentStorageStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new EquipmentStorageStatePayload(target));
        }
    }
}
