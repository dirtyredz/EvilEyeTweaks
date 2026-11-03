package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryPlan;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Single-use server snapshots, fresh preflight, and ordinary physical-slot move-all commits. */
public final class MenuTransfers {
    private static final AtomicLong TOKENS = new AtomicLong();
    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

    private record Session(AbstractContainerMenu menu, StorageAccess access, long token, List<ItemStack> before) { }

    private MenuTransfers() { }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.connection != null
                    && (player.connection.hasChannel(TransferStatePayload.TYPE) || player.connection.hasChannel(io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload.TYPE))) publish(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> SESSIONS.remove(event.getOriginal()));
        // Close/open may both occur between publisher ticks, including reuse of a menu object.
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Close.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Open.class, event -> SESSIONS.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> SESSIONS.remove(event.getEntity()));
    }

    private static boolean eligible(ServerPlayer player) {
        return (TweaksConfig.transfers() || TweaksConfig.sorting()) && player.isAlive() && !player.isSpectator()
                && player.containerMenu.stillValid(player) && player.containerMenu.getCarried().isEmpty();
    }

    private static boolean matches(Session session, ServerPlayer player) {
        if (session.menu() != player.containerMenu || session.before().size() != player.containerMenu.slots.size()) return false;
        for (int i = 0; i < session.before().size(); i++) {
            if (!ItemStack.matches(session.before().get(i), player.containerMenu.getSlot(i).getItem())) return false;
        }
        StorageAccess access = StorageAccess.classify(player, TweaksConfig.deniedMenus());
        return access != null && access.storage().equals(session.access().storage())
                && access.main().equals(session.access().main()) && session.access().unchanged();
    }

    /** Issue a server-owned snapshot. Public for live GameTests; the runtime publisher requires a negotiated channel. */
    public static long describe(ServerPlayer player) {
        if (!eligible(player)) { SESSIONS.remove(player); return 0; }
        StorageAccess access = StorageAccess.classify(player, TweaksConfig.deniedMenus());
        if (access == null) { SESSIONS.remove(player); return 0; }
        Session previous = SESSIONS.get(player);
        if (previous != null && matches(previous, player)) return previous.token();
        long token = TOKENS.incrementAndGet();
        List<ItemStack> before = player.containerMenu.slots.stream().map(slot -> slot.getItem().copy()).toList();
        SESSIONS.put(player, new Session(player.containerMenu, access, token, before));
        return token;
    }

    public static void publish(ServerPlayer player) {
        Session before = SESSIONS.get(player);
        long token = describe(player);
        if (before == null && token == 0 || before != null && before.token() == token) return;
        player.containerMenu.broadcastChanges();
        if (player.connection.hasChannel(TransferStatePayload.TYPE))
            PacketDistributor.sendToPlayer(player, new TransferStatePayload(player.containerMenu.containerId,
                    token != 0 && TweaksConfig.transfers() && !SESSIONS.get(player).access().storage().isEmpty() ? token : 0));
        if (player.connection.hasChannel(io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload.TYPE)) {
            Session current = SESSIONS.get(player);
            PacketDistributor.sendToPlayer(player, new io.github.dirtyredz.evileyetweaks.inventory.sorting.SortStatePayload(
                    player.containerMenu.containerId, TweaksConfig.sorting() ? token : 0,
                    current == null ? List.of() : current.access().main().stream().map(slot -> slot.index).toList(),
                    current == null ? List.of() : current.access().storage().stream().map(slot -> slot.index).toList()));
        }
    }

    /** No supplied items or counts. A token authorizes exactly one attempt against its full server snapshot. */
    public static boolean execute(ServerPlayer player, int container, long token, boolean toPlayer) {
        return execute(player, container, token, toPlayer, TransferMode.ALL);
    }

    public static boolean execute(ServerPlayer player, int container, long token, boolean toPlayer, TransferMode mode) {
        java.util.Objects.requireNonNull(mode);
        Session session = SESSIONS.get(player);
        if (session == null || token == 0 || session.token() != token) return false;
        SESSIONS.remove(player);
        if (container != player.containerMenu.containerId || !eligible(player) || !matches(session, player)) return false;
        if (!TweaksConfig.transfers() || session.access().storage().isEmpty()) return false;
        var from = toPlayer ? session.access().storage() : session.access().main();
        var to = toPlayer ? session.access().main() : session.access().storage();
        Map<InventoryStackKey, ItemStack> prototypes = new HashMap<>();
        for (Slot slot : session.menu().slots) {
            if (!slot.getItem().isEmpty()) prototypes.put(InventoryStackKey.of(slot.getItem(), false), slot.getItem().copy());
        }
        var plan = MoveAllPlanner.plan(facts(player, session.access(), from, prototypes), facts(player, session.access(), to, prototypes), mode);
        List<Slot> slots = new ArrayList<>(from);
        slots.addAll(to);
        List<InventoryPlan.Stack<InventoryStackKey>> planned = new ArrayList<>(plan.sources());
        planned.addAll(plan.destinations());
        return commit(player, session, slots, planned, prototypes);
    }

    /** Source indices are only an ordering hint; the server derives all items and counts. */
    public static boolean sort(ServerPlayer player, int container, long token, boolean main, List<Integer> order) {
        Session session = SESSIONS.get(player);
        if (session == null || token == 0 || session.token() != token) return false;
        SESSIONS.remove(player);
        if (container != player.containerMenu.containerId || !eligible(player) || !matches(session, player)) return false;
        List<Slot> slots = main ? session.access().main() : session.access().storage();
        if (!TweaksConfig.sorting() || slots.isEmpty()) return false;
        Map<InventoryStackKey, ItemStack> prototypes = new HashMap<>();
        for (Slot slot : slots) if (!slot.getItem().isEmpty())
            prototypes.put(InventoryStackKey.of(slot.getItem(), false), slot.getItem().copy());
        var plan = io.github.dirtyredz.evileyetweaks.inventory.sorting.SortPlanner.plan(
                facts(player, session.access(), slots, prototypes), order);
        return plan.isPresent() && commit(player, session, slots, plan.get(), prototypes);
    }

    private static boolean commit(ServerPlayer player, Session session, List<Slot> slots,
            List<InventoryPlan.Stack<InventoryStackKey>> planned, Map<InventoryStackKey, ItemStack> prototypes) {
        List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            var value = planned.get(i);
            ItemStack next = value.isEmpty() ? ItemStack.EMPTY : prototypes.get(value.key()).copyWithCount(Math.toIntExact(value.count()));
            Slot slot = slots.get(i);
            if (!ItemStack.matches(next, slot.getItem())) {
                if (!session.access().movable(slot, player)) return false;
                if (!next.isEmpty() && (!slot.mayPlace(next) || next.getCount() > session.access().capacity(slot, next))) return false;
            }
            result.add(next);
        }
        if (!matches(session, player)) return false;
        session.access().commit(slots, result);
        player.containerMenu.broadcastChanges();
        return true;
    }

    private static List<InventoryPlan.Slot<InventoryStackKey>> facts(ServerPlayer player, StorageAccess access, List<Slot> slots,
            Map<InventoryStackKey, ItemStack> prototypes) {
        var result = new ArrayList<InventoryPlan.Slot<InventoryStackKey>>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            Map<InventoryStackKey, Long> capacities = new HashMap<>();
            prototypes.forEach((key, sample) -> {
                if (slot.mayPlace(sample)) capacities.put(key, (long) access.capacity(slot, sample));
            });
            result.add(new InventoryPlan.Slot<>(slot.index, stack.isEmpty() ? InventoryPlan.Stack.empty()
                    : new InventoryPlan.Stack<>(InventoryStackKey.of(stack, false), stack.getCount()),
                    access.movable(slot, player), capacities));
        }
        return result;
    }
}
