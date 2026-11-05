package io.github.dirtyredz.evileyetweaks.integration.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-only holder of one server snapshot token, bound to the local menu object and the connection that delivered
 * it. The server issues one token per snapshot and consumes it on first use, so every ticket is spent together:
 * {@link #take()} on any ticket consumes them all, and a disconnect clears them all.
 */
final class SnapshotTicket {
    private static final List<SnapshotTicket> ALL = new ArrayList<>();

    private final CustomPacketPayload.Type<?> requestChannel;
    private AbstractContainerMenu menu;
    private long token;
    private Object connection;

    SnapshotTicket(CustomPacketPayload.Type<?> requestChannel) {
        this.requestChannel = requestChannel;
        ALL.add(this);
    }

    static void clearAll() {
        for (SnapshotTicket ticket : ALL) {
            ticket.menu = null;
            ticket.token = 0;
            ticket.connection = null;
        }
    }

    /**
     * Replace the ticket with a state payload's contents.
     *
     * @param current the menu the payload names, or null when there is no local player
     * @return true when the payload's container is the current menu and the token was stored
     */
    boolean accept(AbstractContainerMenu current, int container, long newToken) {
        menu = null;
        token = 0;
        connection = Minecraft.getInstance().getConnection();
        if (current == null || current.containerId != container) return false;
        menu = current;
        token = newToken;
        return true;
    }

    /** True when {@code current} is the ticketed menu on the same connection and the server negotiated the request channel. */
    boolean ready(AbstractContainerMenu current) {
        var client = Minecraft.getInstance();
        return current == menu && token != 0 && connection == client.getConnection()
                && client.getConnection() != null && client.getConnection().hasChannel(requestChannel);
    }

    long token() {
        return token;
    }

    /** Returns this ticket's token and spends every ticket, since the server holds a single token for them all. */
    long take() {
        long taken = token;
        for (SnapshotTicket ticket : ALL) ticket.token = 0;
        return taken;
    }
}
