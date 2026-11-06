package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackStorageAdapter;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.fml.ModList;

/**
 * Loader gate for the storage-mod adapters. Names no storage-mod type: an adapter class is touched only after its
 * mod is known to be loaded, so the pack runs without either mod.
 */
public final class StorageIntegrations {
    public static final String SOPHISTICATED_BACKPACKS = "sophisticatedbackpacks";

    private StorageIntegrations() {
    }

    public static boolean available(StorageKind kind) {
        return switch (kind) {
            case BACKPACK -> ModList.get().isLoaded(SOPHISTICATED_BACKPACKS);
            case ENDER -> false;
        };
    }

    /** Opens the embedded menu of {@code kind} for {@code player}; false when unavailable or refused. */
    public static boolean open(ServerPlayer player, StorageKind kind) {
        if (!available(kind)) {
            return false;
        }
        return switch (kind) {
            case BACKPACK -> BackpackStorageAdapter.open(player);
            case ENDER -> false;
        };
    }

    /** The client menu for opening data of {@code kind}, or null when its integration is unavailable. */
    public static AbstractContainerMenu fromNetwork(StorageKind kind, int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        if (!available(kind)) {
            return null;
        }
        return switch (kind) {
            case BACKPACK -> BackpackStorageAdapter.fromNetwork(containerId, inventory, buf);
            case ENDER -> null;
        };
    }
}
