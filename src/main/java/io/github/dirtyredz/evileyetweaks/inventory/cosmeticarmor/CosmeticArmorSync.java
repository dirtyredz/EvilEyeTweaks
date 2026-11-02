package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Sends cosmetic armour display snapshots: a player's own on login, respawn, dimension change and every change, to
 * every connected client that negotiated the payload; another player's when a client starts tracking them. Clients
 * without Evil Eye Tweaks never receive anything (the payload is optional) and keep seeing real armour.
 */
public final class CosmeticArmorSync {
    private static volatile BiConsumer<ServerPlayer, CosmeticArmorSnapshotPayload> testSender;

    private CosmeticArmorSync() {
    }

    static void changed(CosmeticArmorInventory inventory) {
        broadcast(inventory.owner(), snapshot(inventory));
    }

    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            broadcast(player, snapshot(CosmeticArmorInventory.of(player)));
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (other != player) {
                    send(player, snapshot(CosmeticArmorInventory.of(other)));
                }
            }
        }
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            broadcast(player, snapshot(CosmeticArmorInventory.of(player)));
        }
    }

    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            broadcast(player, snapshot(CosmeticArmorInventory.of(player)));
        }
    }

    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker && event.getTarget() instanceof ServerPlayer target) {
            send(tracker, snapshot(CosmeticArmorInventory.of(target)));
        }
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.server != null) {
            CosmeticArmorSnapshotPayload gone = new CosmeticArmorSnapshotPayload(player.getUUID(),
                    NonNullList.withSize(CosmeticArmorData.SLOTS, ItemStack.EMPTY), 0, true);
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (other != player) {
                    send(other, gone);
                }
            }
        }
    }

    static CosmeticArmorSnapshotPayload snapshot(CosmeticArmorInventory inventory) {
        List<ItemStack> stacks = NonNullList.withSize(CosmeticArmorData.SLOTS, ItemStack.EMPTY);
        if (TweaksConfig.cosmeticArmor().showToOthers()) {
            for (int slot = 0; slot < CosmeticArmorData.SLOTS; slot++) {
                stacks.set(slot, inventory.getItem(slot).copy());
            }
        }
        return new CosmeticArmorSnapshotPayload(inventory.owner().getUUID(), stacks, inventory.skinMask(), false);
    }

    private static void broadcast(ServerPlayer owner, CosmeticArmorSnapshotPayload payload) {
        MinecraftServer server = owner.server;
        if (server == null) {
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer recipient : players) {
            send(recipient, payload);
        }
        if (!players.contains(owner)) {
            send(owner, payload);
        }
    }

    private static void send(ServerPlayer recipient, CosmeticArmorSnapshotPayload payload) {
        BiConsumer<ServerPlayer, CosmeticArmorSnapshotPayload> sender = testSender;
        if (sender != null) {
            sender.accept(recipient, payload);
            return;
        }
        // Fake players (machines, GameTests) have no real connection to negotiate with.
        if (!(recipient instanceof FakePlayer) && recipient.connection != null
                && recipient.connection.hasChannel(CosmeticArmorSnapshotPayload.TYPE)) {
            PacketDistributor.sendToPlayer(recipient, payload);
        }
    }

    /** GameTests capture snapshots here instead of sending them; {@code null} restores sending. */
    public static void captureForTests(BiConsumer<ServerPlayer, CosmeticArmorSnapshotPayload> sender) {
        testSender = sender;
    }
}
