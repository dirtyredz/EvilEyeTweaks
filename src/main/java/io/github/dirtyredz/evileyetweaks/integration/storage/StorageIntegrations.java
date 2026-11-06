package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.integration.storage.enderchests.EnderStorageAdapter;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackSettingsReturn;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackStorageAdapter;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.function.BooleanSupplier;

/**
 * Loader gate for the storage-mod adapters. Names no storage-mod type: an adapter class is touched only after its
 * mod is known to be loaded, so the pack runs without either mod.
 */
public final class StorageIntegrations {
    public static final String SOPHISTICATED_BACKPACKS = "sophisticatedbackpacks";
    public static final String ENDER_CHESTS = "enderchests";

    private StorageIntegrations() {
    }

    /** Registers the adapters' game-bus listeners (only for the mods that are loaded). */
    public static void register() {
        if (available(StorageKind.BACKPACK)) {
            BackpackSettingsReturn.register();
        }
    }

    public static boolean available(StorageKind kind) {
        return switch (kind) {
            case BACKPACK -> ModList.get().isLoaded(SOPHISTICATED_BACKPACKS);
            case ENDER -> ModList.get().isLoaded(ENDER_CHESTS);
        };
    }

    /**
     * Resolves and validates the source {@code kind} would open for {@code player} without changing anything; the
     * returned opening opens the embedded menu (true when it is open). Null when the integration is missing, the
     * player carries no such item, or access is refused (the adapter tells the player why).
     */
    public static BooleanSupplier prepare(ServerPlayer player, StorageKind kind) {
        if (!available(kind)) {
            return null;
        }
        return switch (kind) {
            case BACKPACK -> BackpackStorageAdapter.prepare(player);
            case ENDER -> EnderStorageAdapter.prepare(player);
        };
    }

    /** Opens the embedded menu of {@code kind} for {@code player}; false when unavailable or refused. */
    public static boolean open(ServerPlayer player, StorageKind kind) {
        BooleanSupplier opening = prepare(player, kind);
        return opening != null && opening.getAsBoolean();
    }

    /** The client menu for a backpack opening, or null when its integration is unavailable. */
    public static AbstractContainerMenu fromNetwork(StorageKind kind, int containerId, Inventory inventory, int session,
                                                    RegistryFriendlyByteBuf buf) {
        if (kind != StorageKind.BACKPACK || !available(kind)) {
            return null;
        }
        return BackpackStorageAdapter.fromNetwork(containerId, inventory, session, buf);
    }

    /**
     * True for items an embedded storage tab refuses to take in: backpacks, Ender Pouches and Ender Bags. Refusing them
     * prevents self-insertion and linked-storage cycles; the native screens keep their own nesting rules.
     */
    public static boolean nestable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return available(StorageKind.BACKPACK) && BackpackStorageAdapter.isBackpack(stack)
                || available(StorageKind.ENDER) && EnderStorageAdapter.isEnderStorage(stack);
    }
}
