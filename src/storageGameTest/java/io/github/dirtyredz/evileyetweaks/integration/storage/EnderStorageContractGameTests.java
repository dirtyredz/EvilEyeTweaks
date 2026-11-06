package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EnderStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.PanelTestPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageTransferPolicy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import shetiphian.enderchests.common.misc.ChestHelper;
import shetiphian.enderchests.common.misc.StackHelper;

import java.util.UUID;
import java.util.function.BooleanSupplier;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in storage contract for the Ender tab ({@code -PstorageContractTests}, EnderChests 1.21.1-1.0 on the runtime
 * classpath): a Pouch shows the player's own vanilla ender inventory, Bags with the same owner/code share one live
 * backing, the accessible size is the backing's size, source removal ends the session, and nestable storage is refused.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnderStorageContractGameTests {
    private static final int POUCH_SLOT = 2;

    private EnderStorageContractGameTests() {
    }

    private static Item item(String namespace, String path) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        check(item != Items.AIR, namespace + ":" + path + " is registered");
        return item;
    }

    private static EnderStorageMenu openEnder(PanelTestPlayer player) {
        BooleanSupplier opening = StorageIntegrations.prepare(player, StorageKind.ENDER);
        check(opening != null, "the adapter finds an openable ender item");
        check(opening.getAsBoolean(), "the Ender tab opens");
        return (EnderStorageMenu) player.containerMenu;
    }

    private static ItemStack bag(String owner, String code) {
        return StackHelper.setLink(new ItemStack(item("enderchests", "ender_bag")), code, owner);
    }

    @GameTest(template = EMPTY)
    public static void pouchShowsTheVanillaEnderInventory(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "ender_pouch");
        player.getInventory().setItem(POUCH_SLOT, new ItemStack(item("enderchests", "ender_pouch")));
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        EnderStorageMenu menu = openEnder(player);
        check(menu.storageCapacity() == 27, "a pouch shows the 27-slot ender inventory");
        check(menu.getSlot(0).getItem().is(Items.DIAMOND), "it is the player's own ender inventory");
        menu.setCarried(new ItemStack(Items.IRON_INGOT, 3));
        menu.clicked(1, 0, ClickType.PICKUP, player);
        check(player.getEnderChestInventory().getItem(1).is(Items.IRON_INGOT), "writes land in the vanilla ender inventory");
        check(menu.lockedMenuSlot() == StorageTransferPolicy.menuSlot(POUCH_SLOT, 27), "the pouch's slot is locked");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pouchIsPreferredAndBagIsTheFallback(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "ender_prefer");
        String owner = UUID.randomUUID().toString();
        player.getInventory().setItem(30, bag(owner, StackHelper.BASE_CODES[0]));
        player.getInventory().setItem(POUCH_SLOT, new ItemStack(item("enderchests", "ender_pouch")));
        check(openEnder(player).lockedInventorySlot() == POUCH_SLOT, "the pouch wins over a bag");
        player.closeContainer();
        player.getInventory().setItem(POUCH_SLOT, ItemStack.EMPTY);
        check(openEnder(player).lockedInventorySlot() == 30, "without a pouch the bag opens");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void twoPlayersShareOneBagBacking(GameTestHelper helper) {
        String owner = UUID.randomUUID().toString();
        String code = StackHelper.BASE_CODES[1];
        PanelTestPlayer a = PanelTestPlayer.create(helper, "ender_bag_a");
        PanelTestPlayer b = PanelTestPlayer.create(helper, "ender_bag_b");
        a.getInventory().setItem(10, bag(owner, code));
        b.getInventory().setItem(11, bag(owner, code));
        EnderStorageMenu menuA = openEnder(a);
        EnderStorageMenu menuB = openEnder(b);
        check(menuA.storageCapacity() == ChestHelper.getChest(helper.getLevel(), owner, code).getContainerSize(),
                "the accessible size is the backing's size");
        menuA.setCarried(new ItemStack(Items.IRON_INGOT, 10));
        menuA.clicked(0, 0, ClickType.PICKUP, a);
        check(menuB.getSlot(0).getItem().getCount() == 10, "B sees what A stored: one live backing");
        menuB.clicked(0, 1, ClickType.PICKUP, b);
        check(menuA.getSlot(0).getItem().getCount() == 5 && menuB.getCarried().getCount() == 5, "interleaved withdrawals conserve");
        a.closeContainer();
        check(menuB.getSlot(0).getItem().getCount() == 5, "closing A never overwrites what B sees");
        check(ChestHelper.getChest(helper.getLevel(), owner, code).getItem(0).getCount() == 5, "the backing holds the remainder");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void removingOrRelinkingTheSourceEndsTheSession(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "ender_removed");
        String owner = UUID.randomUUID().toString();
        player.getInventory().setItem(12, bag(owner, StackHelper.BASE_CODES[2]));
        EnderStorageMenu menu = openEnder(player);
        check(menu.stillValid(player), "valid while the bag stays");
        player.getInventory().setItem(12, bag(owner, StackHelper.BASE_CODES[3]));
        check(!menu.stillValid(player), "a bag with another code in the same slot is a different source");
        player.getInventory().setItem(12, ItemStack.EMPTY);
        check(!menu.stillValid(player), "removed source");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nestableStorageIsRefused(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "ender_nest");
        player.getInventory().setItem(POUCH_SLOT, new ItemStack(item("enderchests", "ender_pouch")));
        player.getInventory().setItem(0, new ItemStack(item("sophisticatedbackpacks", "backpack")));
        EnderStorageMenu menu = openEnder(player);
        menu.clicked(StorageTransferPolicy.menuSlot(0, 27), 0, ClickType.QUICK_MOVE, player);
        check(player.getInventory().getItem(0).is(item("sophisticatedbackpacks", "backpack")), "shift-click keeps the backpack out");
        menu.clicked(0, 0, ClickType.SWAP, player);
        check(menu.getSlot(0).getItem().isEmpty(), "number-key swap keeps the backpack out");
        menu.setCarried(new ItemStack(item("enderchests", "ender_pouch")));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        check(menu.getSlot(0).getItem().isEmpty() && !menu.getCarried().isEmpty(), "placing a pouch is refused");
        player.getEnderChestInventory().setItem(5, new ItemStack(item("enderchests", "ender_pouch")));
        menu.setCarried(ItemStack.EMPTY);
        menu.quickMoveStack(player, 5);
        check(player.getEnderChestInventory().getItem(5).isEmpty(), "an existing nested item can still be taken out");
        helper.succeed();
    }
}
