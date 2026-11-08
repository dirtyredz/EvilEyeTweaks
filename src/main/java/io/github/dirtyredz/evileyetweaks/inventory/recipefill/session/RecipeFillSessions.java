package io.github.dirtyredz.evileyetweaks.inventory.recipefill.session;

import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotLifecycle;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The recipe fill's own token domain, separate from the sort/transfer snapshot sessions (a fill never spends their
 * token, nor they its). Per player: the open crafting menu, a consume-once token and the carried-storage availability
 * last published. Publishes to players that negotiated {@code recipe_fill} when an eligible menu opens, when the
 * availability changes (checked every {@link #REFRESH_TICKS} ticks) and right after every attempt. Revoked on every
 * snapshot lifecycle event. Requests carry no items: the token only authorizes one attempt on that menu, and the server
 * plans from live state.
 */
public final class RecipeFillSessions {
    /** How often an unchanged menu re-reads carried storage for availability changes. */
    public static final int REFRESH_TICKS = 10;

    /** Totals per exact key (compared) and one prototype per key (sent). */
    private record Availability(Map<InventoryStackKey, Long> counts, Map<InventoryStackKey, ItemStack> prototypes) {
    }

    private record State(AbstractContainerMenu menu, int container, long token, Availability availability, int checkedAt) {
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeFillSessions.class);
    private static final AtomicLong TOKENS = new AtomicLong();
    /** The last menu whose eligibility was logged per player, so each opened menu is explained exactly once. */
    private static final Map<ServerPlayer, AbstractContainerMenu> DIAGNOSED = new WeakHashMap<>();
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private RecipeFillSessions() {
    }

    /** Register once at mod construction: lifecycle revocation and the per-tick publisher. */
    public static void register() {
        SnapshotLifecycle.revokeOn(STATES::remove);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.connection != null
                    && player.connection.hasChannel(RecipeFillStatePayload.TYPE)) publish(player, false);
        });
    }

    /** True when {@code player} may use a fill on its open menu right now (the cursor is checked at the fill itself). */
    static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.containerMenu.stillValid(player)
                && CraftingMenuAccess.of(player) != null;
    }

    /**
     * Logs, once per opened menu, why a fill is or is not offered on it. A menu that is silently ineligible would
     * otherwise leave no trace on either side (the client only hears about menus the server publishes).
     */
    private static void diagnose(ServerPlayer player, boolean eligible) {
        AbstractContainerMenu menu = player.containerMenu;
        if (DIAGNOSED.get(player) == menu) return;
        DIAGNOSED.put(player, menu);
        if (eligible) {
            LOGGER.info("Recipe fill menu {} ({}): eligible", menu.containerId, menu.getClass().getName());
            return;
        }
        LOGGER.info("Recipe fill menu {} ({}): not eligible (alive={}, spectator={}, stillValid={}, craftingGrid={})", menu.containerId,
                menu.getClass().getName(), player.isAlive(), player.isSpectator(), menu.stillValid(player), CraftingMenuAccess.of(player) != null);
    }

    /**
     * Issue (or keep) the token for the open menu and send it when it changed; {@code force} re-reads carried storage
     * now. Public for live GameTests, which call it without a connection.
     */
    public static long publish(ServerPlayer player, boolean force) {
        State state = STATES.get(player);
        boolean eligible = eligible(player);
        diagnose(player, eligible);
        if (!eligible) {
            if (state != null) {
                STATES.remove(player);
                send(player, new RecipeFillStatePayload(player.containerMenu.containerId, 0, true, List.of()));
            }
            return 0;
        }
        int now = player.tickCount;
        boolean menuChanged = state == null || state.menu() != player.containerMenu;
        if (!force && !menuChanged && state.token() != 0 && now - state.checkedAt() < REFRESH_TICKS && now >= state.checkedAt()) {
            return state.token();
        }
        Availability availability = availability(CarriedIngredientSources.bind(player));
        if (!menuChanged && state.token() != 0 && availability.counts().equals(state.availability().counts())) {
            STATES.put(player, new State(state.menu(), state.container(), state.token(), state.availability(), now));
            return state.token();
        }
        long token = TOKENS.incrementAndGet();
        STATES.put(player, new State(player.containerMenu, player.containerMenu.containerId, token, availability, now));
        send(player, payload(player, token, availability));
        return token;
    }

    /** The state a client would receive for the open menu right now (live carried storage), without touching any session. */
    public static RecipeFillStatePayload currentPayload(ServerPlayer player) {
        return payload(player, 1, availability(CarriedIngredientSources.bind(player)));
    }

    private static RecipeFillStatePayload payload(ServerPlayer player, long token, Availability availability) {
        List<RecipeFillStatePayload.Entry> entries = new ArrayList<>();
        availability.counts().forEach((key, count) -> entries.add(
                new RecipeFillStatePayload.Entry(availability.prototypes().get(key), (int) Math.min(Integer.MAX_VALUE, count))));
        return RecipeFillStatePayload.bounded(player.containerMenu.containerId, token, entries, player.registryAccess());
    }

    private static void send(ServerPlayer player, RecipeFillStatePayload payload) {
        // Fake players (machines, GameTests) have a connection without a channel: never ask it about channels.
        if (!(player instanceof FakePlayer) && player.connection != null && player.connection.hasChannel(RecipeFillStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Withdrawable carried stacks totalled per exact key, in withdrawal order of first appearance. */
    private static Availability availability(List<CarriedIngredientSource> sources) {
        Map<InventoryStackKey, Long> counts = new LinkedHashMap<>();
        Map<InventoryStackKey, ItemStack> prototypes = new LinkedHashMap<>();
        for (CarriedIngredientSource source : sources) {
            List<ItemStack> contents = source.contents();
            for (int i = 0; i < contents.size(); i++) {
                ItemStack stack = contents.get(i);
                if (stack.isEmpty() || !source.withdrawable(i)) continue;
                InventoryStackKey key = InventoryStackKey.of(stack, false);
                counts.merge(key, (long) stack.getCount(), Long::sum);
                prototypes.putIfAbsent(key, stack.copyWithCount(1));
            }
        }
        return new Availability(counts, prototypes);
    }

    /**
     * Consume-once: true only for the current token of the menu {@code container} names, which is spent before any
     * check that follows, so a request can never be replayed. A forged, stale or reused token is refused.
     */
    public static boolean claim(ServerPlayer player, int container, long token) {
        State state = STATES.get(player);
        if (state == null || token == 0 || state.token() != token) return false;
        STATES.put(player, new State(state.menu(), state.container(), 0, state.availability(), state.checkedAt()));
        return state.menu() == player.containerMenu && container == player.containerMenu.containerId && state.container() == container;
    }
}
