package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.storage.StorageIntegrations;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers {@code evileye_tweaks:equipment_storage}, the one menu type every embedded storage tab opens. The type is
 * always registered (registry sync must match on both sides whatever storage mods are installed); construction from
 * the opening data dispatches on {@link StorageKind} to a loader-gated adapter, so no storage-mod type appears here.
 */
public final class EquipmentStorageMenus {
    /** Version of the opening data that precedes the adapter's own data. */
    public static final int PROTOCOL = 1;

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EvilEyeTweaks.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<AbstractContainerMenu>> TYPE =
            MENUS.register("equipment_storage", () -> IMenuTypeExtension.create(EquipmentStorageMenus::fromNetwork));

    private EquipmentStorageMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    /** Writes the header every storage opening starts with; the adapter appends its own data after it. */
    public static void writeHeader(FriendlyByteBuf buf, StorageKind kind) {
        buf.writeVarInt(PROTOCOL);
        kind.write(buf);
    }

    /** Builds the menu described by opening data (client side; GameTests use it to prove the wire round trip). */
    public static AbstractContainerMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        int protocol = buf.readVarInt();
        if (protocol != PROTOCOL) {
            throw new DecoderException("Unsupported equipment storage protocol " + protocol);
        }
        StorageKind kind = StorageKind.read(buf);
        AbstractContainerMenu menu = StorageIntegrations.fromNetwork(kind, containerId, inventory, buf);
        if (menu == null) {
            throw new DecoderException("No storage integration for " + kind);
        }
        return menu;
    }
}
