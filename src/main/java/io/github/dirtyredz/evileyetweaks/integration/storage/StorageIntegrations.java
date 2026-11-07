package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.integration.storage.enderchests.EnderStorageAdapter;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackSettingsReturn;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackStorageAdapter;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageRules;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.function.BooleanSupplier;

/**
 * Loader gate for the storage-mod adapters. Names no storage-mod type: an adapter class is touched only after its
 * mod is known to be loaded, so the pack runs without either mod. Registers the adapters into the core's
 * {@link StorageRules} port and the recipe fill's {@link CarriedIngredientSources} port; neither core imports anything
 * from this package.
 */
public final class StorageIntegrations {
    public static final String SOPHISTICATED_BACKPACKS = "sophisticatedbackpacks";
    public static final String ENDER_CHESTS = "enderchests";

    private StorageIntegrations() {
    }

    /** Registers each loaded mod's adapter into {@link StorageRules}, its carried ingredient source and its listeners. */
    public static void register() {
        if (ModList.get().isLoaded(SOPHISTICATED_BACKPACKS)) {
            StorageRules.register(StorageKind.BACKPACK, new BackpackRules());
            BackpackSettingsReturn.register();
            CarriedIngredientSources.register(SOPHISTICATED_BACKPACKS, CarriedIngredientSources.BACKPACK, BackpackStorageAdapter::ingredients);
        }
        if (ModList.get().isLoaded(ENDER_CHESTS)) {
            StorageRules.register(StorageKind.ENDER, new EnderRules());
            CarriedIngredientSources.register(ENDER_CHESTS, CarriedIngredientSources.POUCH, EnderStorageAdapter::pouchIngredients);
        }
    }

    public static boolean available(StorageKind kind) {
        return StorageRules.available(kind);
    }

    /**
     * Resolves and validates the source {@code kind} would open for {@code player} without changing anything; the
     * returned opening opens the embedded menu (true when it is open). Null when the integration is missing, the
     * player carries no such item, or access is refused (the adapter tells the player why).
     */
    public static BooleanSupplier prepare(ServerPlayer player, StorageKind kind) {
        return StorageRules.prepare(player, kind);
    }

    /** Opens the embedded menu of {@code kind} for {@code player}; false when unavailable or refused. */
    public static boolean open(ServerPlayer player, StorageKind kind) {
        BooleanSupplier opening = prepare(player, kind);
        return opening != null && opening.getAsBoolean();
    }

    /** Sophisticated Backpacks' contribution; instantiated only when that mod is loaded. */
    private static final class BackpackRules implements StorageRules.Adapter {
        @Override
        public BooleanSupplier prepare(ServerPlayer player) {
            return BackpackStorageAdapter.prepare(player);
        }

        @Override
        public AbstractContainerMenu menuFromNetwork(int containerId, Inventory inventory, int session, RegistryFriendlyByteBuf buf) {
            return BackpackStorageAdapter.fromNetwork(containerId, inventory, session, buf);
        }

        @Override
        public boolean isNested(ItemStack stack) {
            return BackpackStorageAdapter.isBackpack(stack);
        }
    }

    /** EnderChests' contribution; instantiated only when that mod is loaded. Its client menu is built by the core. */
    private static final class EnderRules implements StorageRules.Adapter {
        @Override
        public BooleanSupplier prepare(ServerPlayer player) {
            return EnderStorageAdapter.prepare(player);
        }

        @Override
        public AbstractContainerMenu menuFromNetwork(int containerId, Inventory inventory, int session, RegistryFriendlyByteBuf buf) {
            return null;
        }

        @Override
        public boolean isNested(ItemStack stack) {
            return EnderStorageAdapter.isEnderStorage(stack);
        }
    }
}
