package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.inventory.sorting.SortRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Function;

/** Client-only versioned bridge. Descriptor is bound to the local menu object and consumed before sending. */
public final class SortClientBridge {
    private static AbstractContainerMenu menu;
    private static long token;
    private static Object connection;
    private static java.util.List<Integer> main = java.util.List.of(), storage = java.util.List.of();

    private SortClientBridge() { }

    public static void register(IEventBus bus) {
        bus.addListener(InterModEnqueueEvent.class, SortClientBridge::enqueue);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> { menu = null; token = 0; connection = null; });
    }

    private static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded("evileye_client")) return;
        Function<AbstractContainerMenu, CompoundTag> describe = current -> {
            if (!ready(current)) return null;
            CompoundTag tag = new CompoundTag();
            tag.putInt("Container", current.containerId);
            tag.putLong("Token", token);
            tag.putIntArray("Main", main);
            tag.putIntArray("Storage", storage);
            return tag;
        };
        Function<CompoundTag, Boolean> transfer = action -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !ready(effectiveMenu())) return false;
            long request = token;
            TransferClientBridge.consume();
            token = 0;
            PacketDistributor.sendToServer(new SortRequestPayload(effectiveMenu().containerId, request, action.getBoolean("Main"), java.util.Arrays.stream(action.getIntArray("Order")).boxed().toList()));
            return true;
        };
        InterModComms.sendTo("evileye_client", "sort_description_v1", () -> describe);
        InterModComms.sendTo("evileye_client", "sort_request_v1", () -> transfer);
    }

    private static AbstractContainerMenu effectiveMenu() {
        var client = Minecraft.getInstance();
        return client.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
                ? client.player.inventoryMenu : client.player.containerMenu;
    }

    public static void consume() { token = 0; }

    private static boolean ready(AbstractContainerMenu current) {
        var client = Minecraft.getInstance();
        return current == menu && token != 0 && connection == client.getConnection()
                && client.getConnection() != null && client.getConnection().hasChannel(SortRequestPayload.TYPE);
    }

    public static void accept(SortStatePayload payload) {
        var client = Minecraft.getInstance();
        menu = null;
        token = 0;
        connection = client.getConnection();
        if (client.player != null && effectiveMenu().containerId == payload.container()) {
            menu = effectiveMenu();
            token = payload.token();
            main = payload.main();
            storage = payload.storage();
        }
    }
}
