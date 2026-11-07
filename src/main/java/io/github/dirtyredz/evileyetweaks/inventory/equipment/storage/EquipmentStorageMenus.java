package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenuHandoff;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Locale;

/**
 * Registers {@code evileye_tweaks:equipment_storage}, the one menu type every embedded storage tab opens. The type is
 * always registered (registry sync must match on both sides whatever storage mods are installed); construction from
 * the opening data dispatches on {@link StorageKind}: the ender menu is built here (it names no EnderChests type), the
 * native backpack menu through its loader-gated adapter.
 *
 * <p>Opening data: protocol varint, kind byte, session int, then the kind's own data (ender: capacity varint and
 * locked inventory slot + 1 varint; backpack: Sophisticated's context data; trash: capacity varint, always
 * {@value TrashStorageMenu#CAPACITY}).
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
    public static void writeHeader(FriendlyByteBuf buf, StorageKind kind, int session) {
        buf.writeVarInt(PROTOCOL);
        kind.write(buf);
        buf.writeInt(session);
    }

    /** Builds the menu described by opening data (client side; GameTests use it to prove the wire round trip). */
    public static AbstractContainerMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        int protocol = buf.readVarInt();
        if (protocol != PROTOCOL) {
            throw new DecoderException("Unsupported equipment storage protocol " + protocol);
        }
        StorageKind kind = StorageKind.read(buf);
        int session = buf.readInt();
        AbstractContainerMenu menu = switch (kind) {
            case ENDER -> enderFromNetwork(containerId, inventory, session, buf);
            case TRASH -> trashFromNetwork(containerId, inventory, session, buf);
            case BACKPACK -> StorageRules.menuFromNetwork(kind, containerId, inventory, session, buf);
        };
        if (menu == null) {
            throw new DecoderException("No storage integration for " + kind);
        }
        return menu;
    }

    private static EnderStorageMenu enderFromNetwork(int containerId, Inventory inventory, int session, FriendlyByteBuf buf) {
        int capacity = buf.readVarInt();
        int locked = buf.readVarInt() - 1;
        if (capacity < 1 || capacity > EnderStorageMenu.MAX_CAPACITY || locked < -1 || locked > StorageTransferPolicy.OFFHAND_BUTTON) {
            throw new DecoderException("Malformed ender storage opening: capacity " + capacity + ", locked " + locked);
        }
        return new EnderStorageMenu(TYPE.get(), containerId, inventory, new SimpleContainer(capacity), capacity, locked, session, null);
    }

    private static TrashStorageMenu trashFromNetwork(int containerId, Inventory inventory, int session, FriendlyByteBuf buf) {
        int capacity = buf.readVarInt();
        if (capacity != TrashStorageMenu.CAPACITY) {
            throw new DecoderException("Malformed trash opening: capacity " + capacity);
        }
        return new TrashStorageMenu(TYPE.get(), containerId, inventory, session);
    }

    /**
     * Opens the Trash Can tab (server) over a fresh disposal container; true when the menu is open. Authorisation is the
     * caller's (the trash adapter registered in {@link StorageRules}); the caller moves the cursor.
     */
    public static boolean openTrash(ServerPlayer player, Component title) {
        int session = player.getRandom().nextInt();
        player.openMenu(EquipmentMenuHandoff.seamless((id, inventory, p) -> new TrashStorageMenu(TYPE.get(), id, inventory, session),
                title), buf -> {
            writeHeader(buf, StorageKind.TRASH, session);
            buf.writeVarInt(TrashStorageMenu.CAPACITY);
        });
        return player.containerMenu instanceof TrashStorageMenu;
    }

    /** Opens the Ender tab over {@code source} (server); true when the menu is open. The caller moves the cursor. */
    public static boolean openEnder(ServerPlayer player, StorageSource source, Component title) {
        int session = player.getRandom().nextInt();
        int capacity = source.capacity();
        int locked = source.lockedInventorySlot();
        player.openMenu(EquipmentMenuHandoff.seamless((id, inventory, p) -> new EnderStorageMenu(TYPE.get(), id, inventory,
                source.backing(), capacity, locked, session, source), title), buf -> {
            writeHeader(buf, StorageKind.ENDER, session);
            buf.writeVarInt(capacity);
            buf.writeVarInt(locked + 1);
        });
        return player.containerMenu instanceof EnderStorageMenu;
    }

    /**
     * The presentation description of an embedded storage menu, or {@code null} for any other menu:
     * {@code {Protocol, Kind: "backpack"|"ender"|"trash", Session, Container, Capacity, Locked}}.
     */
    public static CompoundTag describe(AbstractContainerMenu menu) {
        if (!(menu instanceof EquipmentStorageMenuAccess storage)) {
            return null;
        }
        CompoundTag root = new CompoundTag();
        root.putInt("Protocol", PROTOCOL);
        root.putString("Kind", storage.storageKind().name().toLowerCase(Locale.ROOT));
        root.putInt("Session", storage.storageSession());
        root.putInt("Container", menu.containerId);
        root.putInt("Capacity", storage.storageCapacity());
        root.putInt("Locked", storage.lockedMenuSlot());
        return root;
    }
}
