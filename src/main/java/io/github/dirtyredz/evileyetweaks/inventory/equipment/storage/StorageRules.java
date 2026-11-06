package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * The core's port to the storage mods. Adapters register themselves per {@link StorageKind} at startup (see
 * {@code integration.storage.StorageIntegrations}); the core asks this registry and imports nothing from
 * {@code integration/storage}. A kind with no registered adapter behaves as unavailable.
 */
public final class StorageRules {
    /** What one storage mod contributes for its kind. */
    public interface Adapter {
        /**
         * Resolves and validates the source this kind would open for {@code player} without changing anything; the
         * returned opening opens the embedded menu (true when it is open). Null when the player carries no such
         * item or access is refused (the adapter tells the player why).
         */
        BooleanSupplier prepare(ServerPlayer player);

        /** The client menu for an opening of this kind, or null when the kind builds its menu elsewhere. */
        AbstractContainerMenu menuFromNetwork(int containerId, Inventory inventory, int session, RegistryFriendlyByteBuf buf);

        /** True for an item this kind's embedded tab must refuse to take in (self-insertion, linked-storage cycles). */
        boolean isNested(ItemStack stack);
    }

    private static final Map<StorageKind, Adapter> ADAPTERS = new ConcurrentHashMap<>();

    private StorageRules() {
    }

    public static void register(StorageKind kind, Adapter adapter) {
        ADAPTERS.put(kind, adapter);
    }

    public static boolean available(StorageKind kind) {
        return ADAPTERS.containsKey(kind);
    }

    /** The opening for {@code kind}, or null when no adapter is registered or the adapter refuses. */
    public static BooleanSupplier prepare(ServerPlayer player, StorageKind kind) {
        Adapter adapter = ADAPTERS.get(kind);
        return adapter == null ? null : adapter.prepare(player);
    }

    /** The client menu a registered adapter builds for {@code kind}, or null when none does. */
    public static AbstractContainerMenu menuFromNetwork(StorageKind kind, int containerId, Inventory inventory, int session,
                                                        RegistryFriendlyByteBuf buf) {
        Adapter adapter = ADAPTERS.get(kind);
        return adapter == null ? null : adapter.menuFromNetwork(containerId, inventory, session, buf);
    }

    /**
     * True for items an embedded storage tab refuses to take in: backpacks, Ender Pouches and Ender Bags. Refusing them
     * prevents self-insertion and linked-storage cycles; the native screens keep their own nesting rules.
     */
    public static boolean nestable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Adapter adapter : ADAPTERS.values()) {
            if (adapter.isNested(stack)) {
                return true;
            }
        }
        return false;
    }
}
