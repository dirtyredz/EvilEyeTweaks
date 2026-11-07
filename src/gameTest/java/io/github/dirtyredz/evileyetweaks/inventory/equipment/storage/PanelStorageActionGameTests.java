package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.sorting.MenuSorting;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.MenuTransfers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Sort (the middle-click key and the action rail) and move-all on the equipment panel's own menus: the equipment menu
 * and the Trash Can sort the player's 27 main slots and offer no transfer; the embedded Ender tab sorts its storage and
 * moves everything both ways. Tokens are issued, consumed once and re-checked against the panel menu's topology; the
 * deny list still applies by menu type.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PanelStorageActionGameTests {
    private PanelStorageActionGameTests() {
    }

    private static List<Integer> indices(List<Slot> slots) {
        return new ArrayList<>(slots.stream().map(slot -> slot.index).toList());
    }

    private static String type(PanelTestPlayer player) {
        return BuiltInRegistries.MENU.getKey(player.containerMenu.getType()).toString();
    }

    /** Stone, diamond, stone in the first three main slots: a sort with the first two swapped packs the stone. */
    private static void seedMain(PanelTestPlayer player) {
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 15));
        player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 2));
        player.getInventory().setItem(11, new ItemStack(Items.STONE, 20));
        player.getInventory().setItem(0, new ItemStack(Items.APPLE, 3));
    }

    private static void sortsMain(PanelTestPlayer player) {
        StorageAccess access = StorageAccess.classify(player, List.of());
        check(access != null && access.storage().isEmpty() && access.main().size() == 27, "main inventory only");
        var before = GameTestFixtures.multiset(player.containerMenu);
        var order = indices(access.main());
        java.util.Collections.swap(order, 0, 1);
        long token = SnapshotSessions.describe(player);
        check(token != 0, "a sort token is issued");
        int container = player.containerMenu.containerId;
        check(!MenuTransfers.execute(player, container, token, true), "no storage, no transfer");
        token = SnapshotSessions.describe(player);
        check(MenuSorting.sort(player, container, token, true, order), "main inventory sorted");
        check(player.getInventory().getItem(9).is(Items.DIAMOND) && player.getInventory().getItem(10).getCount() == 35,
                "diamond first, stone packed");
        check(player.getInventory().getItem(0).is(Items.APPLE), "the hotbar stays put");
        check(before.equals(GameTestFixtures.multiset(player.containerMenu)), "every item conserved");
        check(!MenuSorting.sort(player, container, token, true, order), "replay rejected");
        check(StorageAccess.classify(player, List.of(type(player))) == null, "the deny list still applies");
    }

    @GameTest(template = EMPTY)
    public static void equipmentPanelSortsTheMainInventory(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "actions_equipment");
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        check(EquipmentMenus.open(player), "equipment menu opens");
        seedMain(player);
        sortsMain(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void trashSortsOnlyTheMainInventory(GameTestHelper helper) {
        PanelTestPlayer player = TrashStorageGameTests.withTrash(helper, "actions");
        player.containerMenu.getSlot(0).set(new ItemStack(Items.DIRT, 5));
        seedMain(player);
        sortsMain(player);
        check(player.containerMenu.getSlot(0).getItem().getCount() == 5, "the disposal slots are never touched");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void enderTabSortsAndMovesAll(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "actions_ender");
        var ender = player.getEnderChestInventory();
        ender.setItem(0, new ItemStack(Items.STONE, 40));
        ender.setItem(1, new ItemStack(Items.DIAMOND, 5));
        ender.setItem(2, new ItemStack(Items.STONE, 30));
        check(EquipmentStorageMenus.openEnder(player, new TestStorageSource(ender, -1), Component.literal("Ender")), "ender tab open");
        int container = player.containerMenu.containerId;
        StorageAccess access = StorageAccess.classify(player, List.of());
        check(access != null && access.storage().size() == ender.getContainerSize(), "every storage slot");
        check(access.main().size() == 27 && access.main().get(0).getContainerSlot() == 9, "the 27 main slots, in order");
        var before = GameTestFixtures.multiset(player.containerMenu);
        var order = indices(access.storage());
        java.util.Collections.swap(order, 0, 1);
        check(MenuSorting.sort(player, container, SnapshotSessions.describe(player), false, order), "storage sorted");
        check(ender.getItem(0).is(Items.DIAMOND) && ender.getItem(1).getCount() == 64 && ender.getItem(2).getCount() == 6,
                "diamond first, stone merged and packed");
        check(MenuTransfers.execute(player, container, SnapshotSessions.describe(player), true), "move all to the player");
        check(ender.isEmpty() && player.getInventory().countItem(Items.STONE) == 70, "storage emptied into the inventory");
        check(MenuTransfers.execute(player, container, SnapshotSessions.describe(player), false), "move all back");
        check(player.getInventory().countItem(Items.STONE) == 0 && player.getInventory().countItem(Items.DIAMOND) == 0,
                "the main inventory emptied into storage");
        check(before.equals(GameTestFixtures.multiset(player.containerMenu)), "every item conserved");
        check(StorageAccess.classify(player, List.of(type(player))) == null, "the deny list still applies");
        helper.succeed();
    }
}
