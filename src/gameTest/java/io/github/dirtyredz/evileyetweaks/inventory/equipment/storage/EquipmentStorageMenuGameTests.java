package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The embedded ender menu over the player's vanilla ender inventory (no storage mod needed): ordinary clicks write the
 * live backing, shift-click routing, the locked source, session invalidation and the opening data.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentStorageMenuGameTests {
    private static final int SOURCE = 3;

    private EquipmentStorageMenuGameTests() {
    }

    private record Fixture(PanelTestPlayer player, EnderStorageMenu menu, TestStorageSource source, Container ender) {
        int inventorySlot(int inventoryIndex) {
            return StorageTransferPolicy.menuSlot(inventoryIndex, menu.storageCapacity());
        }
    }

    private static Fixture open(GameTestHelper helper, String name) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "menu_" + name);
        player.getInventory().setItem(SOURCE, new ItemStack(Items.ENDER_EYE));
        TestStorageSource source = new TestStorageSource(player.getEnderChestInventory(), SOURCE);
        check(EquipmentStorageMenus.openEnder(player, source, Component.literal("Ender")), "ender menu opens");
        return new Fixture(player, (EnderStorageMenu) player.containerMenu, source, player.getEnderChestInventory());
    }

    @GameTest(template = EMPTY)
    public static void clicksWriteTheLiveBacking(GameTestHelper helper) {
        Fixture f = open(helper, "clicks");
        f.menu().setCarried(new ItemStack(Items.DIRT, 10));
        f.menu().clicked(0, 0, ClickType.PICKUP, f.player());
        check(f.ender().getItem(0).is(Items.DIRT) && f.ender().getItem(0).getCount() == 10, "placed into the ender inventory");
        f.menu().clicked(0, 1, ClickType.PICKUP, f.player());
        check(f.menu().getCarried().getCount() == 5 && f.ender().getItem(0).getCount() == 5, "right-click splits the stack");
        f.menu().clicked(1, 0, ClickType.PICKUP, f.player());
        check(f.ender().getItem(1).getCount() == 5 && f.menu().getCarried().isEmpty(), "the other half lands in slot 1");
        f.menu().clicked(1, 0, ClickType.THROW, f.player());
        check(f.ender().getItem(1).getCount() == 4, "Q drops one from storage");
        f.menu().setCarried(new ItemStack(Items.DIRT));
        f.menu().clicked(2, 0, ClickType.PICKUP_ALL, f.player());
        check(f.menu().getCarried().getCount() == 10, "double-click gathers from storage, got " + f.menu().getCarried().getCount());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void shiftClickRoutesMergesFirstAndStops(GameTestHelper helper) {
        Fixture f = open(helper, "route");
        f.ender().setItem(0, new ItemStack(Items.STONE, 64));
        f.menu().quickMoveStack(f.player(), 0);
        check(f.player().getInventory().getItem(9).is(Items.STONE), "storage goes to the main inventory first");
        f.ender().setItem(5, new ItemStack(Items.COBBLESTONE, 10));
        f.player().getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 20));
        f.menu().clicked(f.inventorySlot(0), 0, ClickType.QUICK_MOVE, f.player());
        check(f.ender().getItem(5).getCount() == 30, "player to storage merges into the existing stack first");
        for (int i = 0; i < 27; i++) {
            f.ender().setItem(i, new ItemStack(Items.GRAVEL, 64));
        }
        f.player().getInventory().setItem(1, new ItemStack(Items.SAND, 5));
        f.menu().clicked(f.inventorySlot(1), 0, ClickType.QUICK_MOVE, f.player());
        check(f.player().getInventory().getItem(1).getCount() == 5, "full storage: nothing moves and the QUICK_MOVE loop ends");
        check(f.menu().quickMoveStack(f.player(), 999).isEmpty(), "out-of-range index moves nothing");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sourceSlotIsLocked(GameTestHelper helper) {
        Fixture f = open(helper, "locked");
        int locked = f.menu().lockedMenuSlot();
        check(locked == f.inventorySlot(SOURCE), "locked menu slot maps the source's hotbar slot");
        f.menu().clicked(locked, 0, ClickType.PICKUP, f.player());
        check(f.menu().getCarried().isEmpty(), "pickup refused");
        f.menu().clicked(locked, 0, ClickType.THROW, f.player());
        f.menu().clicked(locked, 0, ClickType.QUICK_MOVE, f.player());
        check(f.player().getInventory().getItem(SOURCE).is(Items.ENDER_EYE), "THROW and QUICK_MOVE leave the source in place");
        f.ender().setItem(0, new ItemStack(Items.DIRT));
        f.menu().clicked(0, SOURCE, ClickType.SWAP, f.player());
        check(f.ender().getItem(0).is(Items.DIRT) && f.player().getInventory().getItem(SOURCE).is(Items.ENDER_EYE),
                "number-key swap with the source's hotbar slot refused");
        f.menu().setCarried(new ItemStack(Items.APPLE));
        f.menu().clicked(locked, 0, ClickType.PICKUP, f.player());
        check(f.menu().getCarried().is(Items.APPLE) && f.player().getInventory().getItem(SOURCE).is(Items.ENDER_EYE),
                "placing onto the source refused");
        f.menu().setCarried(new ItemStack(Items.ENDER_EYE));
        f.menu().clicked(1, 0, ClickType.PICKUP_ALL, f.player());
        check(f.player().getInventory().getItem(SOURCE).is(Items.ENDER_EYE), "double-click never gathers the source");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void invalidSourceTakesNoClicks(GameTestHelper helper) {
        Fixture f = open(helper, "invalid");
        f.ender().setItem(0, new ItemStack(Items.DIAMOND, 3));
        check(f.menu().stillValid(f.player()), "valid while the source stays");
        f.player().getInventory().setItem(SOURCE, ItemStack.EMPTY);
        check(!f.menu().stillValid(f.player()), "invalid once the source left its slot");
        f.menu().clicked(0, 0, ClickType.PICKUP, f.player());
        check(f.menu().getCarried().isEmpty() && f.ender().getItem(0).getCount() == 3, "no click after removal");
        check(f.menu().quickMoveStack(f.player(), 0).isEmpty() && f.ender().getItem(0).getCount() == 3, "no direct quick-move after removal");
        f.player().getInventory().setItem(SOURCE, new ItemStack(Items.ENDER_EYE));
        f.source().revoked = true;
        check(!f.menu().stillValid(f.player()), "revoked access invalidates as well");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void openingDataRoundTripsAndDescribes(GameTestHelper helper) {
        Fixture f = open(helper, "wire");
        RegistryFriendlyByteBuf buf = f.player().lastOpeningData;
        AbstractContainerMenu rebuilt = EquipmentStorageMenus.TYPE.get().create(5, f.player().getInventory(), buf);
        check(rebuilt instanceof EnderStorageMenu, "the storage type builds the ender menu");
        EnderStorageMenu client = (EnderStorageMenu) rebuilt;
        check(!buf.isReadable(), "opening data fully consumed");
        check(client.storageCapacity() == 27 && client.slots.size() == 27 + 36, "27 storage slots, then 36 player slots");
        check(client.lockedInventorySlot() == SOURCE && client.storageSession() == f.menu().storageSession(), "lock and session survive");
        CompoundTag description = EquipmentStorageMenus.describe(f.menu());
        check(description != null && "ender".equals(description.getString("Kind")), "described as ender");
        check(description.getInt("Capacity") == 27 && description.getInt("Locked") == f.menu().lockedMenuSlot()
                && description.getInt("Container") == f.menu().containerId, "capacity, lock and container described");
        check(EquipmentStorageMenus.describe(f.player().inventoryMenu) == null, "other menus are not described");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void malformedOpeningDataIsRefused(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "malformed");
        refuses(helper, player, buf -> {
            buf.writeVarInt(EquipmentStorageMenus.PROTOCOL + 1);
            buf.writeByte(StorageKind.ENDER.ordinal());
        }, "unknown protocol");
        refuses(helper, player, buf -> {
            buf.writeVarInt(EquipmentStorageMenus.PROTOCOL);
            buf.writeByte(9);
        }, "unknown kind");
        refuses(helper, player, buf -> ender(buf, 0, 0), "zero capacity");
        refuses(helper, player, buf -> ender(buf, EnderStorageMenu.MAX_CAPACITY + 1, 0), "oversized capacity");
        refuses(helper, player, buf -> ender(buf, 27, 99), "locked slot outside the inventory");
        helper.succeed();
    }

    private static void ender(RegistryFriendlyByteBuf buf, int capacity, int lockedPlusOne) {
        EquipmentStorageMenus.writeHeader(buf, StorageKind.ENDER, 1);
        buf.writeVarInt(capacity);
        buf.writeVarInt(lockedPlusOne);
    }

    private static void refuses(GameTestHelper helper, PanelTestPlayer player, Consumer<RegistryFriendlyByteBuf> writer, String what) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        writer.accept(buf);
        try {
            EquipmentStorageMenus.TYPE.get().create(1, player.getInventory(), buf);
        } catch (DecoderException expected) {
            return;
        }
        check(false, what + " was accepted");
    }

    @GameTest(template = EMPTY)
    public static void backingSeesStartAndStopOpen(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "viewers");
        TestStorageSource.CountingContainer backing = new TestStorageSource.CountingContainer(9);
        TestStorageSource source = new TestStorageSource(backing, -1);
        check(EquipmentStorageMenus.openEnder(player, source, Component.literal("Bag")), "opens over a 9-slot backing");
        check(backing.opened == 1 && backing.closed == 0, "startOpen once on opening");
        EnderStorageMenu menu = (EnderStorageMenu) player.containerMenu;
        check(menu.storageCapacity() == 9 && menu.lockedMenuSlot() == -1, "worn source: nothing locked in the menu");
        player.closeContainer();
        check(backing.closed == 1, "stopOpen once on closing");
        helper.succeed();
    }
}
