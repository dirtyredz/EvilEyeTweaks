package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSession;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Move-all transfers over a claimed {@link SnapshotSession}: ordinary physical-slot commits, plus the v1 state publisher. */
public final class MenuTransfers {
    private MenuTransfers() { }

    /** Publish the transfer token to players that negotiated transfer-v1. */
    public static void register() {
        SnapshotSessions.addPublisher(new SnapshotSessions.Publisher() {
            @Override public CustomPacketPayload.Type<?> channel() { return TransferStatePayload.TYPE; }
            @Override public void send(ServerPlayer player, SnapshotSession current, long token) {
                PacketDistributor.sendToPlayer(player, new TransferStatePayload(player.containerMenu.containerId,
                        token != 0 && TweaksConfig.inventoryActions().transfers() && !current.access().storage().isEmpty() ? token : 0));
            }
        });
    }

    /** No supplied items or counts. A token authorizes exactly one attempt against its full server snapshot. */
    public static boolean execute(ServerPlayer player, int container, long token, boolean toPlayer) {
        return execute(player, container, token, toPlayer, TransferMode.ALL);
    }

    public static boolean execute(ServerPlayer player, int container, long token, boolean toPlayer, TransferMode mode) {
        java.util.Objects.requireNonNull(mode);
        SnapshotSession session = SnapshotSessions.claim(player, container, token);
        if (session == null) return false;
        if (!TweaksConfig.inventoryActions().transfers() || session.access().storage().isEmpty()) return false;
        var from = toPlayer ? session.access().storage() : session.access().main();
        var to = toPlayer ? session.access().main() : session.access().storage();
        var prototypes = SnapshotSession.prototypesOf(session.menu().slots);
        var plan = MoveAllPlanner.plan(session.facts(player, from, prototypes), session.facts(player, to, prototypes), mode);
        List<Slot> slots = new ArrayList<>(from);
        slots.addAll(to);
        List<InventoryPlan.Stack<InventoryStackKey>> planned = new ArrayList<>(plan.sources());
        planned.addAll(plan.destinations());
        return session.commit(player, slots, planned, prototypes);
    }
}
