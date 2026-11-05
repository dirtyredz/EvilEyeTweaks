package io.github.dirtyredz.evileyetweaks.inventory.actions;

import io.github.dirtyredz.evileyetweaks.config.InventoryActionSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-player store of {@link SnapshotSession}s shared by the menu actions (transfer, sort): issues tokens, revokes
 * sessions on every lifecycle event, hands a session out at most once ({@link #claim}), and publishes state to the
 * features that registered a {@link Publisher}. Knows no feature; features depend on it, never on each other.
 */
public final class SnapshotSessions {
    /** A feature's view of a fresh snapshot, sent when the session changes and the player negotiated its channel. */
    public interface Publisher {
        CustomPacketPayload.Type<?> channel();

        /** @param current the live session, null when none; @param token its token, 0 when none */
        void send(ServerPlayer player, SnapshotSession current, long token);
    }

    private static final AtomicLong TOKENS = new AtomicLong();
    private static final Map<ServerPlayer, SnapshotSession> SESSIONS = new WeakHashMap<>();
    private static final List<Publisher> PUBLISHERS = new ArrayList<>();

    private SnapshotSessions() { }

    /** Register once at mod construction: lifecycle revocation and the per-tick publisher. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.connection != null
                    && PUBLISHERS.stream().anyMatch(publisher -> player.connection.hasChannel(publisher.channel()))) publish(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> SESSIONS.remove(event.getOriginal()));
        // Close/open may both occur between publisher ticks, including reuse of a menu object.
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Close.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Open.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> SESSIONS.remove(event.getEntity()));
    }

    public static void addPublisher(Publisher publisher) {
        PUBLISHERS.add(publisher);
    }

    private static boolean eligible(ServerPlayer player) {
        InventoryActionSettings settings = TweaksConfig.inventoryActions();
        return (settings.transfers() || settings.sorting()) && player.isAlive() && !player.isSpectator()
                && player.containerMenu.stillValid(player) && player.containerMenu.getCarried().isEmpty();
    }

    /** Issue (or keep) the server-owned snapshot token for the open menu; 0 when nothing is eligible. Public for live GameTests. */
    public static long describe(ServerPlayer player) {
        if (!eligible(player)) { SESSIONS.remove(player); return 0; }
        StorageAccess access = StorageAccess.classify(player, TweaksConfig.inventoryActions().deniedMenus());
        if (access == null) { SESSIONS.remove(player); return 0; }
        SnapshotSession previous = SESSIONS.get(player);
        if (previous != null && previous.matches(player)) return previous.token();
        long token = TOKENS.incrementAndGet();
        SESSIONS.put(player, SnapshotSession.capture(player, access, token));
        return token;
    }

    public static void publish(ServerPlayer player) {
        SnapshotSession before = SESSIONS.get(player);
        long token = describe(player);
        if (before == null && token == 0 || before != null && before.token() == token) return;
        player.containerMenu.broadcastChanges();
        SnapshotSession current = SESSIONS.get(player);
        for (Publisher publisher : PUBLISHERS) {
            if (player.connection.hasChannel(publisher.channel())) publisher.send(player, current, token);
        }
    }

    /**
     * Consume-once: validates the token against the stored session, removes it so it can never be replayed, then
     * re-checks container id, eligibility and the full snapshot. Null on any failure. Callers check their own
     * feature switch afterwards.
     */
    public static SnapshotSession claim(ServerPlayer player, int container, long token) {
        SnapshotSession session = SESSIONS.get(player);
        if (session == null || token == 0 || session.token() != token) return null;
        SESSIONS.remove(player);
        if (container != player.containerMenu.containerId || !eligible(player) || !session.matches(player)) return null;
        return session;
    }
}
