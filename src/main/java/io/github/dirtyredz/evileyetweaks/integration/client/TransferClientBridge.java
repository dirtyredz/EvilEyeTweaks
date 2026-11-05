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
    private static final SnapshotTicket TICKET = new SnapshotTicket(TransferRequestPayload.TYPE);

    private TransferClientBridge() { }

    public static void register(IEventBus bus) {
        bus.addListener(InterModEnqueueEvent.class, TransferClientBridge::enqueue);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> SnapshotTicket.clearAll());
    }

    private static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded("evileye_client")) return;
        Function<AbstractContainerMenu, CompoundTag> describe = current -> {
            if (!TICKET.ready(current)) return null;
            CompoundTag tag = new CompoundTag();
            tag.putInt("Container", current.containerId);
            tag.putLong("Token", TICKET.token());
            return tag;
        };
        Function<Boolean, Boolean> transfer = toPlayer -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !TICKET.ready(player.containerMenu)) return false;
            PacketDistributor.sendToServer(new TransferRequestPayload(player.containerMenu.containerId, TICKET.take(), toPlayer));
            return true;
        };
        Function<CompoundTag, Boolean> transferV2 = action -> {
            var client = Minecraft.getInstance();
            if (client.player == null || !TICKET.ready(client.player.containerMenu) || client.getConnection() == null
                    || !client.getConnection().hasChannel(TransferRequestV2Payload.TYPE)
                    || !action.contains("ToPlayer", net.minecraft.nbt.Tag.TAG_BYTE)
                    || !action.contains("Matching", net.minecraft.nbt.Tag.TAG_BYTE)) return false;
            PacketDistributor.sendToServer(new TransferRequestV2Payload(client.player.containerMenu.containerId,
                    TICKET.take(), action.getBoolean("ToPlayer"), action.getBoolean("Matching") ? TransferMode.MATCHING : TransferMode.ALL));
            return true;
        };
        InterModComms.sendTo("evileye_client", "transfer_request_v2", () -> transferV2);
        InterModComms.sendTo("evileye_client", "transfer_description_v1", () -> describe);
        InterModComms.sendTo("evileye_client", "transfer_request_v1", () -> transfer);
    }

    public static void accept(TransferStatePayload payload) {
        var player = Minecraft.getInstance().player;
        TICKET.accept(player == null ? null : player.containerMenu, payload.container(), payload.token());
    }
}
