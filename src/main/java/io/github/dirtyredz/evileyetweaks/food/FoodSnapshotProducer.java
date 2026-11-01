package io.github.dirtyredz.evileyetweaks.food;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Sends a player's saturation and exhaustion when they change. The last snapshot sent is kept per
 * player object, so a respawned player (a new object) or a new login always receives a fresh one, and
 * entries leave with the player.
 */
public final class FoodSnapshotProducer {
    private static final Map<ServerPlayer, FoodSnapshot> LAST_SENT = new WeakHashMap<>();
    private static volatile BiConsumer<ServerPlayer, FoodSnapshot> testSender;

    private FoodSnapshotProducer() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            publishIfChanged(player);
        }
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SENT.remove(player);
        }
    }

    /** Sends the player's current values if they differ from the last ones it received. */
    public static void publishIfChanged(ServerPlayer player) {
        if (!TweaksConfig.food().syncFoodSnapshots()) {
            return;
        }
        BiConsumer<ServerPlayer, FoodSnapshot> sender = testSender;
        if (sender == null && (player.connection == null || !player.connection.hasChannel(FoodSnapshotPayload.TYPE))) {
            return;
        }
        FoodData food = player.getFoodData();
        FoodSnapshot next = new FoodSnapshot(food.getSaturationLevel(), food.getExhaustionLevel());
        if (!FoodSnapshot.worthSending(LAST_SENT.get(player), next)) {
            return;
        }
        LAST_SENT.put(player, next);
        if (sender != null) {
            sender.accept(player, next);
        } else {
            PacketDistributor.sendToPlayer(player, new FoodSnapshotPayload(next.saturation(), next.exhaustion()));
        }
    }

    /** GameTests capture snapshots here instead of sending them; {@code null} restores sending. */
    public static void captureForTests(BiConsumer<ServerPlayer, FoodSnapshot> sender) {
        testSender = sender;
        LAST_SENT.clear();
    }
}
