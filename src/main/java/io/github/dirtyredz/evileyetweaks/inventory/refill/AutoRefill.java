package io.github.dirtyredz.evileyetweaks.inventory.refill;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.inventory.actions.InventoryStackKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Server-thread, transient opt-in state. Only ordinary player main storage supplies either hand. */
public final class AutoRefill {
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private static final class State {
        final Map<InteractionHand, Intent> pending = new EnumMap<>(InteractionHand.class);
        boolean enabled;
        boolean suspended;
    }

    private record Intent(ItemStack used, int selected, long tick, Object level) { }

    private AutoRefill() { }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PlayerDestroyItemEvent.class, AutoRefill::destroyed);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingEntityUseItemEvent.Finish.class, AutoRefill::finished);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) tick(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> STATES.remove(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, event -> {
            STATES.remove(event.getOriginal());
            STATES.remove(event.getEntity());
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> clearPending(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open.class, event -> clearPending(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close.class, event -> clearPending(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.item.ItemTossEvent.class, event -> clearPending(event.getPlayer()));
    }

    private static void clearPending(Object player) {
        State state = STATES.get(player);
        if (state != null) state.pending.clear();
    }

    /** Called only by the negotiated preference payload; preferences never authorize a particular stack. */
    public static void preferences(ServerPlayer player, boolean enabled, boolean suspended) {
        State state = STATES.computeIfAbsent(player, ignored -> new State());
        if (state.enabled != enabled || state.suspended != suspended) state.pending.clear();
        state.enabled = enabled;
        state.suspended = suspended;
    }

    public static void destroyed(PlayerDestroyItemEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() != null) {
            capture(player, event.getHand(), event.getOriginal());
        }
    }

    public static void finished(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getResultStack().isEmpty()) {
            capture(player, event.getHand(), event.getItem());
        }
    }

    private static boolean eligible(ServerPlayer player, State state) {
        return state != null && state.enabled && !state.suspended && TweaksConfig.inventoryActions().autoRefill()
                && player.isAlive() && !player.isSpectator() && !player.isCreative()
                && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty();
    }

    private static void capture(ServerPlayer player, InteractionHand hand, ItemStack used) {
        State state = STATES.get(player);
        if (hand == null || used.isEmpty() || !eligible(player, state) || RefillStacks.loyalty(used)) return;
        state.pending.put(hand, new Intent(used.copy(), player.getInventory().selected,
                player.level().getGameTime(), player.level()));
    }

    /** Post native operation: validate the final result and commit two player-inventory cells together. */
    public static void tick(ServerPlayer player) {
        State state = STATES.get(player);
        if (!eligible(player, state)) {
            if (state != null) state.pending.clear();
            return;
        }
        Inventory inventory = player.getInventory();
        boolean changed = false;
        for (InteractionHand hand : InteractionHand.values()) {
            int target = hand == InteractionHand.MAIN_HAND ? inventory.selected : 40;
            ItemStack held = inventory.getItem(target);
            Intent intent = state.pending.remove(hand);
            int source = -1;
            if ((held.isEmpty() && intent == null) || (!held.isEmpty() && (!held.isDamageableItem()
                    || held.getCount() != 1 || held.getMaxDamage() - held.getDamageValue() > RefillPolicy.RESERVE))) continue;
            var candidates = new ArrayList<RefillPolicy.Candidate<InventoryStackKey>>();
            for (int index = 9; index < 36; index++) {
                ItemStack stack = inventory.getItem(index);
                if (!stack.isEmpty()) candidates.add(RefillStacks.candidate(index, stack));
            }
            if (held.isEmpty() && intent != null) {
                long age = player.level().getGameTime() - intent.tick();
                boolean fresh = intent.level() == player.level() && age >= 0 && age <= 1
                        && intent.selected() == inventory.selected;
                var context = new RefillPolicy.Context(RefillPolicy.Cause.USE,
                        hand == InteractionHand.MAIN_HAND ? RefillPolicy.Hand.SELECTED : RefillPolicy.Hand.OFFHAND,
                        true, false, true, fresh, true, false);
                source = RefillPolicy.consumed(context, InventoryStackKey.of(intent.used(), false), candidates);
            } else if (!held.isEmpty() && held.getCount() == 1 && held.isDamageableItem() && !player.isUsingItem()) {
                source = RefillPolicy.tool(RefillStacks.candidate(target, held), candidates);
            }
            if (source >= 9 && source < 36) {
                // No callbacks between these writes: Inventory owns both cells. Keep the worn tool in the supply slot.
                ItemStack spare = inventory.getItem(source);
                inventory.setItem(source, held);
                inventory.setItem(target, spare);
                changed = true;
            }
        }
        if (changed) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }
}
