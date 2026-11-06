package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentMenuHandoff;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackSettingsContainerMenu;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Returns the settings round trip to the embedded tab. Leaving Sophisticated's settings screen sends its empty open
 * payload, and the server reopens a plain native {@link BackpackContainer} over the settings menu's context. A player
 * who opened settings from the embedded tab is flagged; when that native menu opens it is replaced (by a server task,
 * outside the opening call) with the embedded menu over the same context, carrying the cursor. Any other menu clears
 * the flag, as does logging out.
 */
public final class BackpackSettingsReturn {
    private static final Set<UUID> EXPECTING = new HashSet<>();

    private BackpackSettingsReturn() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Open.class, BackpackSettingsReturn::onOpen);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> EXPECTING.remove(event.getEntity().getUUID()));
    }

    static void expect(ServerPlayer player) {
        EXPECTING.add(player.getUUID());
    }

    /** True while a settings round trip from the embedded tab is in progress for {@code player}. */
    public static boolean expecting(Player player) {
        return EXPECTING.contains(player.getUUID());
    }

    private static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !EXPECTING.contains(player.getUUID())) {
            return;
        }
        AbstractContainerMenu menu = event.getContainer();
        if (menu instanceof BackpackSettingsContainerMenu || menu instanceof EmbeddedBackpackMenu) {
            return;
        }
        EXPECTING.remove(player.getUUID());
        if (menu.getClass() == BackpackContainer.class) {
            BackpackContainer nativeMenu = (BackpackContainer) menu;
            player.server.tell(new TickTask(player.server.getTickCount(), () -> reopen(player, nativeMenu)));
        }
    }

    private static void reopen(ServerPlayer player, BackpackContainer nativeMenu) {
        if (player.containerMenu != nativeMenu || !player.isAlive() || player.hasDisconnected()) {
            return;
        }
        ItemStack carried = EquipmentMenuHandoff.takeCarried(player);
        boolean opened = BackpackStorageAdapter.open(player, nativeMenu.getBackpackContext());
        EquipmentMenuHandoff.deliver(player, carried, opened);
    }
}
