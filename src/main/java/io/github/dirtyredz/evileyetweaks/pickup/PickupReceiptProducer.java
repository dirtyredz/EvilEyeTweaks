package io.github.dirtyredz.evileyetweaks.pickup;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Observes item pick-ups and sends a receipt for whatever other mods absorbed during the event
 * (backpacks, Dank Storage pick-up modes). Two listeners bracket the event: the first (highest
 * priority) copies the stack, the last (lowest) compares. Nothing here moves or changes items.
 */
public final class PickupReceiptProducer {
    /** Per-event snapshots; weak so a listener that throws cannot leak entries. */
    private static final Map<ItemEntityPickupEvent.Pre, ItemStack> BEFORE = new WeakHashMap<>();
    private static volatile BiConsumer<ServerPlayer, ItemStack> testSender;

    private PickupReceiptProducer() {
    }

    public static void onPickupStart(ItemEntityPickupEvent.Pre event) {
        ItemEntity entity = event.getItemEntity();
        if (!TweaksConfig.pickup().backpackReceipts() || !(event.getPlayer() instanceof ServerPlayer)
                || entity.isRemoved() || entity.getItem().isEmpty()) {
            return;
        }
        BEFORE.put(event, entity.getItem().copy());
    }

    public static void onPickupEnd(ItemEntityPickupEvent.Pre event) {
        ItemStack before = BEFORE.remove(event);
        if (before == null || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ItemEntity entity = event.getItemEntity();
        int amount = PickupReceiptPolicy.absorbed(before.getCount(), entity.getItem().getCount(), entity.isRemoved());
        if (amount > 0) {
            send(player, before.copyWithCount(amount));
        }
    }

    private static void send(ServerPlayer player, ItemStack received) {
        BiConsumer<ServerPlayer, ItemStack> sender = testSender;
        if (sender != null) {
            sender.accept(player, received);
        } else if (player.connection != null && player.connection.hasChannel(PickupReceiptPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new PickupReceiptPayload(received));
        }
    }

    /** GameTests capture receipts here instead of sending them; {@code null} restores sending. */
    public static void captureForTests(BiConsumer<ServerPlayer, ItemStack> sender) {
        testSender = sender;
    }
}
