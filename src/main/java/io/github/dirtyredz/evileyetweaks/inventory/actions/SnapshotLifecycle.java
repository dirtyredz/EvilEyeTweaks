package io.github.dirtyredz.evileyetweaks.inventory.actions;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.function.Consumer;

/**
 * The lifecycle events that end every server-owned menu snapshot: logging out, respawn cloning (the original player),
 * closing or opening a menu (both may happen between ticks, including reuse of a menu object) and changing dimension.
 * Shared by the session stores so each keeps its own tokens and eligibility but none forgets an event.
 */
public final class SnapshotLifecycle {
    private SnapshotLifecycle() {
    }

    /** Registers {@code revoke} for every snapshot-ending event; call once per store at mod construction. */
    public static void revokeOn(Consumer<Player> revoke) {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> revoke.accept(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> revoke.accept(event.getOriginal()));
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Close.class, event -> revoke.accept(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Open.class, event -> revoke.accept(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> revoke.accept(event.getEntity()));
    }
}
