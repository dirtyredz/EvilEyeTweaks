package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenuHandoff;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageTransitions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The panel's Trash Can menu against the live server: a fresh disposal per opening, ordinary insertion, retrieval and
 * quick-move while open, disposal only when the player leaves, a refused departure keeping everything, the cursor
 * surviving every switch, and nothing shared between players. Evil Eye Essentials is absent here, so the trash request
 * itself is refused; the tests open the menu directly, as the trash adapter would.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrashStorageGameTests {
    private static final int MAIN = TrashStorageMenu.CAPACITY;
    private static final int HOTBAR = MAIN + StorageTransferPolicy.MAIN_SLOTS;

    private TrashStorageGameTests() {
    }

    /** A player with the equipment menu open who then switched to the trash through the shared transition. */
    static PanelTestPlayer withTrash(GameTestHelper helper, String name) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "trash_" + name);
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        check(EquipmentMenus.open(player), "equipment menu opens");
        // What the transition does for an authorised trash request (the adapter is absent without Essentials).
        ItemStack carried = EquipmentMenuHandoff.takeCarried(player);
        boolean opened = EquipmentStorageMenus.openTrash(player, Component.literal("Trash"));
        EquipmentMenuHandoff.deliver(player, carried, opened);
        check(opened, "trash opens from the equipment menu");
        check(player.containerMenu instanceof TrashStorageMenu, "the trash menu replaced the equipment menu");
        return player;
    }

    @GameTest(template = EMPTY)
    public static void openingDataRebuildsTheClientMenu(GameTestHelper helper) {
        PanelTestPlayer player = withTrash(helper, "wire");
        AbstractContainerMenu client = EquipmentStorageMenus.fromNetwork(player.containerMenu.containerId, player.getInventory(),
                player.lastOpeningData);
        check(client instanceof TrashStorageMenu, "the client builds the trash menu");
        check(client.slots.size() == TrashStorageMenu.CAPACITY + 36, "36 disposal slots, then the player's 36");
        check(EquipmentStorageMenus.describe(client).getString("Kind").equals("trash"), "described as trash");
        check(EquipmentStorageMenus.describe(client).getInt("Capacity") == TrashStorageMenu.CAPACITY, "capacity described");
        check(!player.lastClosedClient, "opening the trash does not close the client screen first");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void itemsGoInAndComeBackWhileOpen(GameTestHelper helper) {
        PanelTestPlayer player = withTrash(helper, "in_out");
        AbstractContainerMenu menu = player.containerMenu;
        menu.getSlot(HOTBAR).set(new ItemStack(Items.COBBLESTONE, 20));
        menu.clicked(HOTBAR, 0, ClickType.QUICK_MOVE, player);
        check(menu.getSlot(0).getItem().is(Items.COBBLESTONE) && menu.getSlot(0).getItem().getCount() == 20,
                "shift-click from the hotbar puts the stack in the trash");
        check(player.getInventory().countItem(Items.COBBLESTONE) == 0, "and out of the inventory");
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        check(player.getInventory().countItem(Items.COBBLESTONE) == 20, "shift-click from the trash gives it back");
        check(menu.getSlot(MAIN).getItem().is(Items.COBBLESTONE), "into the main inventory first");
        check(menu.getSlot(0).getItem().isEmpty(), "the trash slot is empty again");
        menu.clicked(MAIN, 0, ClickType.PICKUP, player);
        menu.clicked(5, 0, ClickType.PICKUP, player);
        check(menu.getSlot(5).getItem().getCount() == 20 && menu.getCarried().isEmpty(), "ordinary clicks place into the trash");
        menu.clicked(5, 0, ClickType.PICKUP, player);
        check(menu.getCarried().getCount() == 20, "and pick back up from it");
        menu.clicked(MAIN + 1, 0, ClickType.PICKUP, player);
        check(player.getInventory().countItem(Items.COBBLESTONE) == 20, "nothing lost on the way");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void leavingDisposesOnlyTheTrash(GameTestHelper helper) {
        PanelTestPlayer player = withTrash(helper, "leave");
        AbstractContainerMenu trash = player.containerMenu;
        trash.getSlot(3).set(new ItemStack(Items.ROTTEN_FLESH, 12));
        trash.getSlot(HOTBAR + 2).set(new ItemStack(Items.BREAD, 5));
        trash.setCarried(new ItemStack(Items.ARROW, 9));
        check(EquipmentStorageTransitions.request(player, trash.containerId, Target.EQUIPMENT), "back to equipment");
        check(player.containerMenu instanceof EquipmentMenu, "equipment menu open");
        check(trash.getSlot(3).getItem().isEmpty(), "what was left in the trash is gone");
        check(player.getInventory().countItem(Items.ROTTEN_FLESH) == 0, "and did not come back to the inventory");
        check(player.getInventory().countItem(Items.BREAD) == 5, "the player's own items stay");
        check(player.containerMenu.getCarried().is(Items.ARROW) && player.containerMenu.getCarried().getCount() == 9
                && player.getInventory().countItem(Items.ARROW) == 0, "the cursor rode along exactly once");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void refusedDepartureKeepsEverything(GameTestHelper helper) {
        PanelTestPlayer player = withTrash(helper, "refused");
        AbstractContainerMenu trash = player.containerMenu;
        trash.getSlot(0).set(new ItemStack(Items.DIRT, 30));
        trash.setCarried(new ItemStack(Items.STICK, 4));
        check(!EquipmentStorageTransitions.request(player, trash.containerId + 1, Target.EQUIPMENT), "a stale request is refused");
        check(!EquipmentStorageTransitions.request(player, trash.containerId, Target.ENDER), "a missing target is refused");
        check(player.containerMenu == trash, "the trash stays open");
        check(trash.getSlot(0).getItem().getCount() == 30, "its contents stay");
        check(trash.getCarried().getCount() == 4, "the cursor stays");
        check(EquipmentStorageTransitions.request(player, trash.containerId, Target.TRASH) && player.containerMenu == trash,
                "asking for the trash while it is shown is a no-op");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void trashIsRefusedWithoutItsProvider(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "trash_no_provider");
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        check(EquipmentMenus.open(player), "equipment menu opens");
        AbstractContainerMenu menu = player.containerMenu;
        menu.setCarried(new ItemStack(Items.APPLE, 2));
        check(!StorageRules.available(StorageKind.TRASH), "no Essentials, no trash adapter");
        check(!EquipmentStorageTransitions.request(player, menu.containerId, Target.TRASH), "trash refused");
        check(player.containerMenu == menu && menu.getCarried().getCount() == 2, "menu and cursor untouched");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cursorSurvivesAFullInventory(GameTestHelper helper) {
        PanelTestPlayer player = withTrash(helper, "full");
        AbstractContainerMenu trash = player.containerMenu;
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.GRAVEL, 64));
        }
        trash.setCarried(new ItemStack(Items.DIAMOND, 3));
        check(EquipmentStorageTransitions.request(player, trash.containerId, Target.EQUIPMENT), "leave with a full inventory");
        check(player.containerMenu.getCarried().is(Items.DIAMOND) && player.containerMenu.getCarried().getCount() == 3,
                "the cursor is on the next menu, not lost or trashed");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void playersNeverShareATrash(GameTestHelper helper) {
        PanelTestPlayer first = withTrash(helper, "first");
        PanelTestPlayer second = withTrash(helper, "second");
        first.containerMenu.getSlot(0).set(new ItemStack(Items.EMERALD, 1));
        check(second.containerMenu.getSlot(0).getItem().isEmpty(), "the second player's trash is its own");
        check(first.containerMenu.getSlot(MAIN).container != second.containerMenu.getSlot(MAIN).container, "and so is the inventory");
        helper.succeed();
    }
}
