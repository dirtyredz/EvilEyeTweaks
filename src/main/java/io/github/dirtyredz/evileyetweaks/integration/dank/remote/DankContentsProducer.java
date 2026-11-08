package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import tfar.dankstorage.inventory.DankInventory;
import tfar.dankstorage.item.DankItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Sends a player the contents of the Dank Storages in their inventory and offhand when they change (checked every
 * {@link #INTERVAL} ticks, only for connections that negotiated the channel). Reached only behind the Dank loader gate.
 * The last signature sent is kept per player object, so a new login or respawn always gets a fresh snapshot.
 */
public final class DankContentsProducer {
    public static final int INTERVAL = 10;
    private static final Map<ServerPlayer, Long> LAST_SENT = new WeakHashMap<>();
    private static volatile BiConsumer<ServerPlayer, DankContentsPayload> testSender;

    private DankContentsProducer() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % INTERVAL == 0) {
            publishIfChanged(player);
        }
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SENT.remove(player);
        }
    }

    public static void publishIfChanged(ServerPlayer player) {
        BiConsumer<ServerPlayer, DankContentsPayload> sender = testSender;
        if (sender == null && (player.connection == null || !player.connection.hasChannel(DankContentsPayload.TYPE))) {
            return;
        }
        DankContentsPayload payload = collect(player);
        long signature = signature(payload);
        if (signature == LAST_SENT.getOrDefault(player, 0L)) {
            return;
        }
        LAST_SENT.put(player, signature);
        if (sender != null) {
            sender.accept(player, payload);
        } else {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** The carried Danks (inventory then offhand), one entry per frequency, capped by the wire limits. */
    public static DankContentsPayload collect(ServerPlayer player) {
        Map<Integer, DankContentsPayload.Dank> found = new LinkedHashMap<>();
        Inventory inventory = player.getInventory();
        List<ItemStack> carried = new ArrayList<>(inventory.items);
        carried.addAll(inventory.offhand);
        for (ItemStack stack : carried) {
            if (found.size() >= DankContentsPayload.MAX_DANKS) {
                break;
            }
            if (!(stack.getItem() instanceof DankItem)) {
                continue;
            }
            int frequency = DankItem.getFrequency(stack);
            if (frequency < 0 || found.containsKey(frequency)) {
                continue;
            }
            DankInventory dank = DankItem.getInventoryFrom(stack, player.server);
            if (dank == null) {
                continue;
            }
            List<ItemStack> stacks = new ArrayList<>();
            for (int slot = 0; slot < dank.slotCount() && stacks.size() < DankContentsPayload.MAX_STACKS; slot++) {
                ItemStack inSlot = dank.getItemDank(slot);
                if (!inSlot.isEmpty()) {
                    stacks.add(inSlot.copy());
                }
            }
            found.put(frequency, new DankContentsPayload.Dank(frequency, List.copyOf(stacks)));
        }
        return new DankContentsPayload(List.copyOf(found.values()));
    }

    /** Order-sensitive hash of frequencies, item identities (with components) and counts; 0 for no Danks. */
    public static long signature(DankContentsPayload payload) {
        long hash = 0;
        for (DankContentsPayload.Dank dank : payload.danks()) {
            hash = hash * 31 + dank.frequency() + 1;
            for (ItemStack stack : dank.stacks()) {
                hash = hash * 31 + ItemStack.hashItemAndComponents(stack);
                hash = hash * 31 + stack.getCount();
            }
        }
        return hash;
    }

    /** GameTests capture payloads here instead of sending them; {@code null} restores sending. */
    public static void captureForTests(BiConsumer<ServerPlayer, DankContentsPayload> sender) {
        testSender = sender;
        LAST_SENT.clear();
    }
}
