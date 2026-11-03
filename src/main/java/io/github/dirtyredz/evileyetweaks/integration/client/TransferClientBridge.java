package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferRequestV2Payload;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferMode;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.TransferStatePayload;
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
public final class TransferClientBridge {
    private static AbstractContainerMenu menu;
    private static long token;
    private static Object connection;

    private TransferClientBridge() { }

    public static void register(IEventBus bus) {
        bus.addListener(InterModEnqueueEvent.class, TransferClientBridge::enqueue);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> { menu = null; token = 0; connection = null; });
    }

    private static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded("evileye_client")) return;
        Function<AbstractContainerMenu, CompoundTag> describe = current -> {
            if (!ready(current)) return null;
            CompoundTag tag = new CompoundTag();
            tag.putInt("Container", current.containerId);
            tag.putLong("Token", token);
            return tag;
        };
        Function<Boolean, Boolean> transfer = toPlayer -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !ready(player.containerMenu)) return false;
            long request = token;
            SortClientBridge.consume();
            token = 0;
            PacketDistributor.sendToServer(new TransferRequestPayload(player.containerMenu.containerId, request, toPlayer));
            return true;
        };
        Function<CompoundTag, Boolean> transferV2 = action -> {
            var client = Minecraft.getInstance();
            if (client.player == null || !ready(client.player.containerMenu) || client.getConnection() == null
                    || !client.getConnection().hasChannel(TransferRequestV2Payload.TYPE)
                    || !action.contains("ToPlayer", net.minecraft.nbt.Tag.TAG_BYTE)
                    || !action.contains("Matching", net.minecraft.nbt.Tag.TAG_BYTE)) return false;
            long request = token;
            SortClientBridge.consume();
            token = 0;
            PacketDistributor.sendToServer(new TransferRequestV2Payload(client.player.containerMenu.containerId,
                    request, action.getBoolean("ToPlayer"), action.getBoolean("Matching") ? TransferMode.MATCHING : TransferMode.ALL));
            return true;
        };
        InterModComms.sendTo("evileye_client", "transfer_request_v2", () -> transferV2);
        InterModComms.sendTo("evileye_client", "transfer_description_v1", () -> describe);
        InterModComms.sendTo("evileye_client", "transfer_request_v1", () -> transfer);
    }

    public static void consume() { token = 0; }

    private static boolean ready(AbstractContainerMenu current) {
        var client = Minecraft.getInstance();
        return current == menu && token != 0 && connection == client.getConnection()
                && client.getConnection() != null && client.getConnection().hasChannel(TransferRequestPayload.TYPE);
    }

    public static void accept(TransferStatePayload payload) {
        var client = Minecraft.getInstance();
        menu = null;
        token = 0;
        connection = client.getConnection();
        if (client.player != null && client.player.containerMenu.containerId == payload.container()) {
            menu = client.player.containerMenu;
            token = payload.token();
        }
    }
}
