package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackStorageAdapter;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.EmbeddedBackpackMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedcore.common.gui.ISyncedContainer;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.network.SyncContainerClientDataPayload;
import net.p3pp3rf1y.sophisticatedcore.network.TransferItemsPayload;

import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in storage contract ({@code -PstorageContractTests}, Sophisticated Core 1.5.28 / Backpacks 3.26.20 on the
 * runtime classpath): the feasibility gate for reusing Sophisticated's own {@code BackpackContainer} under the
 * equipment panel's menu type. Fake players never run {@code openMenu}, so the menu is built directly, exactly as
 * {@code BackpackStorageAdapter.open} builds it, and the native packet handlers are invoked with a stub context.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EmbeddedBackpackGameTests {
    private static final ResourceLocation BACKPACK = ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", "backpack");
    /** First main-inventory (non-hotbar) slot: Sophisticated's transfer button skips the hotbar. */
    private static final int MAIN_SLOT = 9;
    private static final int BACKPACK_SLOT = 20;

    private EmbeddedBackpackGameTests() {
    }

    private static ServerPlayer playerWithBackpack(GameTestHelper helper, String name) {
        ServerPlayer player = GameTestFixtures.player(helper, "storage_" + name);
        ItemStack backpack = new ItemStack(BuiltInRegistries.ITEM.get(BACKPACK));
        check(!backpack.isEmpty() && backpack.getItem() != Items.AIR, "sophisticatedbackpacks:backpack is registered");
        player.getInventory().setItem(BACKPACK_SLOT, backpack);
        return player;
    }

    private static EmbeddedBackpackMenu open(ServerPlayer player, int containerId) {
        BackpackContext.Item context = BackpackStorageAdapter.firstBackpack(player);
        check(context != null, "Sophisticated's provider finds the backpack in the inventory");
        EmbeddedBackpackMenu menu = new EmbeddedBackpackMenu(containerId, player, context, 7);
        player.containerMenu = menu;
        return menu;
    }

    /** A payload context whose player is {@code player} and whose queued work runs at once (handlers run on the server thread). */
    private static IPayloadContext context(ServerPlayer player) {
        return (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[]{IPayloadContext.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "player" -> player;
                    case "enqueueWork" -> {
                        Object work = args[0];
                        if (work instanceof Runnable runnable) {
                            runnable.run();
                            yield CompletableFuture.completedFuture(null);
                        }
                        yield CompletableFuture.completedFuture(((java.util.function.Supplier<?>) work).get());
                    }
                    case "toString" -> "StubPayloadContext";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static int playerSlot(AbstractContainerMenu menu, Inventory inventory, int inventoryIndex) {
        for (Slot slot : menu.slots) {
            if (slot.container == inventory && slot.getContainerSlot() == inventoryIndex) {
                return slot.index;
            }
        }
        throw new AssertionError("no menu slot for inventory index " + inventoryIndex);
    }

    private static ItemStack stored(ServerPlayer player, int slot) {
        return BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT)).getInventoryHandler().getStackInSlot(slot);
    }

    /** The type substitution: native menu class hierarchy, the panel's type, valid over the bound source. */
    @GameTest(template = EMPTY)
    public static void embeddedMenuIsNativeUnderPanelType(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "type");
        EmbeddedBackpackMenu menu = open(player, 7);
        check(menu instanceof BackpackContainer, "is Sophisticated's BackpackContainer");
        check(menu instanceof StorageContainerMenuBase<?>, "is a StorageContainerMenuBase (transfer, slot and stack payloads match it)");
        check(menu instanceof ISyncedContainer, "is an ISyncedContainer (client-data payload matches it)");
        check(menu.getType() == EquipmentStorageMenus.TYPE.get(), "reports the panel's storage menu type");
        check(menu.getNumberOfStorageInventorySlots() == 27, "leather backpack exposes 27 storage slots, got " + menu.getNumberOfStorageInventorySlots());
        check(menu.stillValid(player), "valid while the backpack stays in its slot");
        helper.succeed();
    }

    /** The client menu builds from the opening data the server writes (header + Sophisticated's own context). */
    @GameTest(template = EMPTY)
    public static void openingDataRoundTrips(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "wire");
        BackpackContext.Item context = BackpackStorageAdapter.firstBackpack(player);
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        BackpackStorageAdapter.writeOpeningData(buf, player, context, 7);
        AbstractContainerMenu menu = EquipmentStorageMenus.TYPE.get().create(9, player.getInventory(), buf);
        check(menu instanceof EmbeddedBackpackMenu, "the storage type's factory builds the embedded backpack menu");
        check(menu.getType() == EquipmentStorageMenus.TYPE.get(), "rebuilt menu keeps the panel's type");
        check(!buf.isReadable(), "opening data fully consumed, " + buf.readableBytes() + " bytes left");
        check(((EmbeddedBackpackMenu) menu).getNumberOfStorageInventorySlots() == 27, "rebuilt menu has the same storage size");
        helper.succeed();
    }

    /** Ordinary clicks move items through native slots and persist into the backpack item. */
    @GameTest(template = EMPTY)
    public static void clicksPersistThroughNativeSlots(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "clicks");
        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 10));
        EmbeddedBackpackMenu menu = open(player, 11);
        menu.clicked(playerSlot(menu, player.getInventory(), 0), 0, ClickType.QUICK_MOVE, player);
        check(player.getInventory().getItem(0).isEmpty(), "quick move took the hotbar stack");
        check(menu.getSlot(0).getItem().is(Items.DIRT) && menu.getSlot(0).getItem().getCount() == 10, "storage slot 0 shows 10 dirt");
        check(stored(player, 0).is(Items.DIRT) && stored(player, 0).getCount() == 10, "the backpack item's own handler holds 10 dirt");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        check(menu.getCarried().getCount() == 10, "pickup from the storage slot");
        menu.clicked(1, 1, ClickType.PICKUP, player);
        check(menu.getSlot(1).getItem().getCount() == 1 && menu.getCarried().getCount() == 9, "right-click places one");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.removed(player);
        BackpackContainer nativeMenu = new BackpackContainer(12, player, BackpackStorageAdapter.firstBackpack(player));
        check(nativeMenu.getSlot(0).getItem().getCount() == 9 && nativeMenu.getSlot(1).getItem().getCount() == 1,
                "Sophisticated's own menu sees what the embedded menu stored");
        helper.succeed();
    }

    /** The header controls' native packets: sort (client-data payload) and both transfer arrows. */
    @GameTest(template = EMPTY)
    public static void nativeControlPacketsReachEmbeddedMenu(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "packets");
        player.getInventory().setItem(MAIN_SLOT, new ItemStack(Items.COBBLESTONE, 32));
        EmbeddedBackpackMenu menu = open(player, 13);
        TransferItemsPayload.handlePayload(new TransferItemsPayload(false, false), context(player));
        check(player.getInventory().getItem(MAIN_SLOT).isEmpty(), "transfer-to-storage arrow emptied the main inventory stack");
        check(stored(player, 0).is(Items.COBBLESTONE), "cobblestone is in the backpack");

        BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT)).getInventoryHandler()
                .setStackInSlot(5, new ItemStack(Items.APPLE, 3));
        CompoundTag sort = new CompoundTag();
        sort.putString("action", "sort");
        SyncContainerClientDataPayload.handlePayload(new SyncContainerClientDataPayload(sort), context(player));
        check(!stored(player, 0).isEmpty() && !stored(player, 1).isEmpty() && stored(player, 5).isEmpty(),
                "sort button's packet compacted the backpack (slots 0 and 1 filled, 5 emptied)");

        TransferItemsPayload.handlePayload(new TransferItemsPayload(true, false), context(player));
        check(stored(player, 0).isEmpty() && stored(player, 1).isEmpty(), "transfer-to-inventory arrow emptied the backpack");
        check(player.getInventory().countItem(Items.COBBLESTONE) == 32 && player.getInventory().countItem(Items.APPLE) == 3,
                "every item came back to the player");
        check(player.containerMenu == menu, "the embedded menu stays open throughout");
        helper.succeed();
    }

    /** Source binding is native: removing the backpack invalidates the menu before its next mutation. */
    @GameTest(template = EMPTY)
    public static void removedSourceInvalidatesMenu(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "removed");
        EmbeddedBackpackMenu menu = open(player, 15);
        check(menu.stillValid(player), "valid before removal");
        ItemStack backpack = player.getInventory().removeItemNoUpdate(BACKPACK_SLOT);
        check(!menu.stillValid(player), "invalid once the backpack left its slot");
        player.getInventory().setItem(BACKPACK_SLOT + 1, backpack);
        check(!menu.stillValid(player), "still invalid when the backpack reappears in another slot (bound to the slot)");
        EmbeddedBackpackMenu second = open(player, 16);
        player.getInventory().setItem(BACKPACK_SLOT + 1, new ItemStack(BuiltInRegistries.ITEM.get(BACKPACK)));
        check(!second.stillValid(player), "invalid when a different backpack replaces the bound one in the same slot");
        helper.succeed();
    }
}
