package io.github.dirtyredz.evileyetweaks.inventory.equipment.switching;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EnderStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.PanelTestPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.TestStorageSource;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Switching between the equipment menu and a storage tab: stale and foreign requests are refused without moving
 * anything, the cursor moves exactly once, the 2x2 grid returns to the inventory, and a failed opening never loses the
 * cursor. Storage mods are absent here, so storage tabs open over a {@link TestStorageSource}.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentStorageTransitionGameTests {
    private EquipmentStorageTransitionGameTests() {
    }

    private static PanelTestPlayer withEquipment(GameTestHelper helper, String name) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "transition_" + name);
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        check(EquipmentMenus.open(player), "equipment menu opens");
        return player;
    }

    private static boolean openTestEnder(PanelTestPlayer player, TestStorageSource source) {
        return EquipmentStorageTransitions.switchTo(player, () -> EquipmentStorageMenus.openEnder(player, source, Component.literal("Ender")));
    }

    @GameTest(template = EMPTY)
    public static void staleRequestsAreRefusedUntouched(GameTestHelper helper) {
        PanelTestPlayer player = withEquipment(helper, "stale");
        AbstractContainerMenu menu = player.containerMenu;
        menu.setCarried(new ItemStack(Items.DIRT, 5));
        check(!EquipmentStorageTransitions.request(player, menu.containerId + 1, Target.EQUIPMENT), "wrong container id refused");
        check(!EquipmentStorageTransitions.request(player, menu.containerId + 1, Target.ENDER), "wrong container id refused for storage");
        check(player.containerMenu == menu && menu.getCarried().getCount() == 5, "menu and cursor untouched");
        player.containerMenu = player.inventoryMenu;
        check(!EquipmentStorageTransitions.request(player, 0, Target.EQUIPMENT), "the inventory menu is not a panel menu");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void spectatorsAreRefused(GameTestHelper helper) {
        PanelTestPlayer player = withEquipment(helper, "spectator");
        AbstractContainerMenu menu = player.containerMenu;
        player.setGameMode(GameType.SPECTATOR);
        check(!EquipmentStorageTransitions.request(player, menu.containerId, Target.BACKPACK), "spectator refused");
        check(player.containerMenu == menu, "nothing opened");
        player.setGameMode(GameType.SURVIVAL);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void missingStorageIsRefusedBeforeAnythingMoves(GameTestHelper helper) {
        PanelTestPlayer player = withEquipment(helper, "missing");
        AbstractContainerMenu menu = player.containerMenu;
        menu.getSlot(EquipmentSlotLayout.CRAFT_START).set(new ItemStack(Items.STICK, 2));
        menu.setCarried(new ItemStack(Items.APPLE, 3));
        check(!EquipmentStorageTransitions.request(player, menu.containerId, Target.ENDER), "no ender item: refused");
        check(!EquipmentStorageTransitions.request(player, menu.containerId, Target.BACKPACK), "no backpack: refused");
        check(player.containerMenu == menu && menu.getCarried().getCount() == 3, "menu and cursor untouched");
        check(menu.getSlot(EquipmentSlotLayout.CRAFT_START).getItem().getCount() == 2, "crafting grid untouched");
        check(EquipmentStorageTransitions.request(player, menu.containerId, Target.EQUIPMENT) && player.containerMenu == menu,
                "asking for the tab already shown is a no-op");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void equipmentToStorageCarriesCursorAndReturnsGrid(GameTestHelper helper) {
        PanelTestPlayer player = withEquipment(helper, "to_storage");
        AbstractContainerMenu equipment = player.containerMenu;
        equipment.getSlot(EquipmentSlotLayout.CRAFT_START + 1).set(new ItemStack(Items.STICK, 2));
        equipment.setCarried(new ItemStack(Items.DIRT, 7));
        TestStorageSource source = new TestStorageSource(player.getEnderChestInventory(), -1);
        check(openTestEnder(player, source), "storage tab opens");
        check(player.containerMenu instanceof EnderStorageMenu, "the ender menu replaced the equipment menu");
        check(!player.lastClosedClient, "switching does not close the client screen first");
        check(player.containerMenu.getCarried().is(Items.DIRT) && player.containerMenu.getCarried().getCount() == 7,
                "the cursor rode along exactly once");
        check(player.getInventory().countItem(Items.DIRT) == 0, "the cursor was not also stowed");
        check(player.getInventory().countItem(Items.STICK) == 2, "the crafting grid returned to the inventory");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void storageBackToEquipmentCarriesCursor(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "transition_back");
        TestStorageSource.CountingContainer backing = new TestStorageSource.CountingContainer(27);
        check(EquipmentStorageMenus.openEnder(player, new TestStorageSource(backing, -1), Component.literal("Ender")), "storage open");
        AbstractContainerMenu storage = player.containerMenu;
        storage.setCarried(new ItemStack(Items.GOLD_INGOT, 4));
        check(EquipmentStorageTransitions.request(player, storage.containerId, Target.EQUIPMENT), "back to equipment");
        check(player.containerMenu instanceof EquipmentMenu, "equipment menu open");
        check(player.containerMenu.getCarried().getCount() == 4 && player.getInventory().countItem(Items.GOLD_INGOT) == 0,
                "cursor moved, not duplicated or stowed");
        check(backing.closed == 1, "the storage backing saw its viewer leave");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void failedOpeningNeverLosesTheCursor(GameTestHelper helper) {
        PanelTestPlayer player = withEquipment(helper, "failed");
        player.containerMenu.setCarried(new ItemStack(Items.EMERALD, 6));
        boolean opened = EquipmentStorageTransitions.switchTo(player, () -> {
            player.closeContainer();
            return false;
        });
        check(!opened, "the opening failed");
        check(player.containerMenu == player.inventoryMenu, "back on the inventory menu");
        check(player.getInventory().countItem(Items.EMERALD) == 6, "the cursor stack returned to the inventory");
        helper.succeed();
    }
}
