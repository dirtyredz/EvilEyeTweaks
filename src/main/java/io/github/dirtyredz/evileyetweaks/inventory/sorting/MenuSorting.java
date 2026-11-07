package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSession;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageTopology;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Server-validated sorts over a claimed {@link SnapshotSession}, plus the sort-v1 state publisher. */
public final class MenuSorting {
    private MenuSorting() { }

    /** Publish the sort token and slot groups to players that negotiated sort-v1. */
    public static void register() {
        SnapshotSessions.addPublisher(new SnapshotSessions.Publisher() {
            @Override public CustomPacketPayload.Type<?> channel() { return SortStatePayload.TYPE; }
            @Override public void send(ServerPlayer player, SnapshotSession current, long token) {
                PacketDistributor.sendToPlayer(player, new SortStatePayload(
                        player.containerMenu.containerId, TweaksConfig.inventoryActions().sorting() ? token : 0,
                        current == null ? List.of() : current.access().main().stream().map(slot -> slot.index).toList(),
                        current == null ? List.of() : advertised(current.access())));
            }
        });
    }

    /**
     * The storage indices published to the client. A store that sorts itself ignores the client's order, so its list is
     * only the grouping hint and is capped at the wire bound (a Netherite backpack has more slots than that); every
     * other store is classified within the bound already.
     */
    static List<Integer> advertised(StorageAccess access) {
        var indices = access.storage().stream().map(slot -> slot.index);
        return (access.nativeStorageSort() == null ? indices : indices.limit(StorageTopology.MAX_STORAGE_INDICES)).toList();
    }

    /** Source indices are only an ordering hint; the server derives all items and counts. */
    public static boolean sort(ServerPlayer player, int container, long token, boolean main, List<Integer> order) {
        SnapshotSession session = SnapshotSessions.claim(player, container, token);
        if (session == null) return false;
        List<Slot> slots = main ? session.access().main() : session.access().storage();
        if (!TweaksConfig.inventoryActions().sorting() || slots.isEmpty()) return false;
        Runnable nativeSort = main ? null : session.access().nativeStorageSort();
        if (nativeSort != null) {
            nativeSort.run();
            player.containerMenu.broadcastChanges();
            return true;
        }
        var prototypes = SnapshotSession.prototypesOf(slots);
        var plan = SortPlanner.plan(session.facts(player, slots, prototypes), order);
        return plan.isPresent() && session.commit(player, slots, plan.get(), prototypes);
    }
}
