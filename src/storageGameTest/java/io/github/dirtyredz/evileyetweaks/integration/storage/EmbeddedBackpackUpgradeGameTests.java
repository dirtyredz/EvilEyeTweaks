package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.BackpackStorageAdapter;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.EmbeddedBackpackMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.crafting.CraftingUpgradeContainer;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in storage contract ({@code -PstorageContractTests}): pins the server-side upgrade surface of
 * {@link EmbeddedBackpackMenu} that Evil Eye Client's Backpack dock relies on. Upgrade slots and upgrade-container slots
 * are addressed by native slot ids that lie beyond {@code menu.slots} (they live in {@code menu.upgradeSlots} and are
 * resolved by {@code getSlot}); installing an upgrade rebuilds the menu's upgrade containers; the enabled flag is kept
 * in the backpack; removing an upgrade while its container is open loses nothing. No production behaviour is added: the
 * tests only observe Sophisticated's own menu under the panel's type.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EmbeddedBackpackUpgradeGameTests {
    private static final int BACKPACK_SLOT = 20;

    private EmbeddedBackpackUpgradeGameTests() {
    }

    private static Item item(String path) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", path));
        check(item != Items.AIR, "sophisticatedbackpacks:" + path + " is registered");
        return item;
    }

    private static ServerPlayer playerWithBackpack(GameTestHelper helper, String name) {
        ServerPlayer player = GameTestFixtures.player(helper, "upgrade_" + name);
        player.getInventory().setItem(BACKPACK_SLOT, new ItemStack(item("backpack")));
        return player;
    }

    private static EmbeddedBackpackMenu open(ServerPlayer player, int containerId) {
        BackpackContext.Item context = BackpackStorageAdapter.firstBackpack(player);
        check(context != null, "Sophisticated's provider finds the backpack in the inventory");
        EmbeddedBackpackMenu menu = new EmbeddedBackpackMenu(containerId, player, context, 7);
        player.containerMenu = menu;
        return menu;
    }

    private static IBackpackWrapper wrapper(ServerPlayer player) {
        return BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT));
    }

    /** Puts {@code upgrade} on the cursor and left-clicks the first upgrade slot by its native id. Returns that id. */
    private static int install(EmbeddedBackpackMenu menu, ServerPlayer player, Item upgrade) {
        int id = menu.getFirstUpgradeSlot();
        menu.setCarried(new ItemStack(upgrade));
        menu.clicked(id, 0, ClickType.PICKUP, player);
        check(menu.getCarried().isEmpty(), "the cursor stack went into the upgrade slot, cursor holds " + menu.getCarried());
        check(menu.getSlot(id).getItem().is(upgrade), "the upgrade slot shows the installed upgrade");
        return id;
    }

    private static CraftingUpgradeContainer craftingContainer(EmbeddedBackpackMenu menu) {
        for (UpgradeContainerBase<?, ?> container : menu.getUpgradeContainers().values()) {
            if (container instanceof CraftingUpgradeContainer crafting) {
                return crafting;
            }
        }
        throw new AssertionError("no CraftingUpgradeContainer among " + menu.getUpgradeContainers());
    }

    private static void place(EmbeddedBackpackMenu menu, ServerPlayer player, Slot slot, ItemStack stack) {
        menu.setCarried(stack);
        menu.clicked(slot.index, 0, ClickType.PICKUP, player);
        check(menu.getCarried().isEmpty(), "stack placed into slot " + slot.index + ", cursor holds " + menu.getCarried());
    }

    private static int count(Inventory inventory, Item item) {
        return inventory.countItem(item);
    }

    private static int dropped(GameTestHelper helper, Item item) {
        int total = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(-1.0E4, -64, -1.0E4, 1.0E4, 512, 1.0E4))) {
            if (entity.getItem().is(item)) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }

    @GameTest(template = EMPTY)
    public static void installAndRemoveUpgradeThroughNativeSlotIds(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "install");
        EmbeddedBackpackMenu menu = open(player, 21);
        Item crafting = item("crafting_upgrade");
        int id = menu.getFirstUpgradeSlot();
        check(id == menu.slots.size(), "the first upgrade slot id follows menu.slots (" + id + " vs " + menu.slots.size() + ")");
        check(menu.getNumberOfUpgradeSlots() >= 1 && menu.upgradeSlots.size() >= 1, "the backpack exposes upgrade slots");
        check(menu.getUpgradeContainers().isEmpty(), "no upgrade container before an upgrade is installed");
        check(menu.getSlot(id) == menu.upgradeSlots.get(0), "getSlot resolves the native id through upgradeSlots");

        install(menu, player, crafting);
        check(wrapper(player).getUpgradeHandler().getStackInSlot(0).is(crafting), "the backpack wrapper's upgrade handler holds the upgrade");
        check(menu.getUpgradeContainers().size() == 1 && menu.getUpgradeContainers().containsKey(0),
                "an upgrade container appeared keyed by upgrade slot 0: " + menu.getUpgradeContainers().keySet());
        for (UpgradeContainerBase<?, ?> container : menu.getUpgradeContainers().values()) {
            for (Slot slot : container.getSlots()) {
                check(slot.index >= menu.slots.size(), "container slot id " + slot.index + " lies beyond menu.slots (" + menu.slots.size() + ")");
                check(menu.getSlot(slot.index) == slot, "getSlot(" + slot.index + ") resolves the container's own slot");
            }
        }

        menu.clicked(menu.getFirstUpgradeSlot(), 0, ClickType.PICKUP, player);
        check(menu.getCarried().is(crafting) && menu.getCarried().getCount() == 1, "the upgrade came back onto the cursor");
        check(menu.getSlot(menu.getFirstUpgradeSlot()).getItem().isEmpty(), "the upgrade slot is empty again");
        check(wrapper(player).getUpgradeHandler().getStackInSlot(0).isEmpty(), "the wrapper's upgrade handler is empty again");
        check(menu.getUpgradeContainers().isEmpty(), "the upgrade container is gone");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void craftingContainerCreatesAndCrafts(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "crafting");
        EmbeddedBackpackMenu menu = open(player, 22);
        install(menu, player, item("crafting_upgrade"));
        CraftingUpgradeContainer container = craftingContainer(menu);
        List<Slot> slots = container.getSlots();
        check(slots.size() == 10, "9 grid slots plus the result slot, got " + slots.size());
        for (Slot slot : slots) {
            check(menu.upgradeSlots.contains(slot), "container slot " + slot.index + " is registered in menu.upgradeSlots");
            check(menu.getSlot(slot.index) == slot, "getSlot(" + slot.index + ") resolves it");
        }
        Slot result = slots.get(9);
        for (int grid : new int[]{0, 1, 3, 4}) {
            place(menu, player, slots.get(grid), new ItemStack(Items.OAK_PLANKS));
        }
        check(result.getItem().is(Items.CRAFTING_TABLE) && result.getItem().getCount() == 1,
                "2x2 oak planks shows a crafting table in the result slot, shows " + result.getItem());

        menu.clicked(result.index, 0, ClickType.PICKUP, player);
        check(menu.getCarried().is(Items.CRAFTING_TABLE) && menu.getCarried().getCount() == 1,
                "taking the result puts a crafting table on the cursor, cursor holds " + menu.getCarried());
        for (int grid : new int[]{0, 1, 3, 4}) {
            check(slots.get(grid).getItem().isEmpty(), "grid slot " + grid + " consumed, holds " + slots.get(grid).getItem());
        }
        check(result.getItem().isEmpty(), "result slot empty after the grid was consumed");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void enableStateSyncAndPersistence(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "enable");
        EmbeddedBackpackMenu menu = open(player, 23);
        install(menu, player, item("pickup_upgrade"));
        check(menu.canDisableUpgrade(0), "a pickup upgrade can be disabled");
        check(menu.getUpgradeEnabled(0), "enabled by default");
        menu.setUpgradeEnabled(0, false);
        check(!menu.getUpgradeEnabled(0), "disabled after the server-side setUpgradeEnabled");

        EmbeddedBackpackMenu fresh = open(player, 24);
        check(!fresh.getUpgradeEnabled(0), "a fresh menu over the same backpack still sees it disabled (persisted in the backpack)");
        check(!wrapper(player).getUpgradeHandler().getSlotWrappers().get(0).isEnabled(), "the backpack's own wrapper agrees");

        // the client's packet path: SyncContainerClientDataPayload -> handlePacket
        CompoundTag packet = new CompoundTag();
        packet.putInt("upgradeSlot", 0);
        packet.putBoolean("upgradeEnabled", true);
        fresh.handlePacket(packet);
        check(fresh.getUpgradeEnabled(0) && open(player, 25).getUpgradeEnabled(0), "the client packet re-enables it and persists");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void upgradeRemovalWhileItsContainerIsOpen(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "removal");
        EmbeddedBackpackMenu menu = open(player, 26);
        Item crafting = item("crafting_upgrade");
        install(menu, player, crafting);
        CraftingUpgradeContainer container = craftingContainer(menu);
        menu.setOpenTabId(0);
        container.setIsOpen(true);
        check(menu.getOpenContainer().isPresent(), "the crafting container is the open tab");
        place(menu, player, container.getSlots().get(0), new ItemStack(Items.OAK_PLANKS, 5));

        menu.clicked(menu.getFirstUpgradeSlot(), 0, ClickType.PICKUP, player);
        check(menu.getCarried().is(crafting), "removed the upgrade onto the cursor, cursor holds " + menu.getCarried());
        check(menu.getUpgradeContainers().isEmpty(), "the container is gone");
        check(menu.getOpenContainer().isEmpty(), "no open container remains");
        int loose = count(player.getInventory(), Items.OAK_PLANKS) + dropped(helper, Items.OAK_PLANKS);
        for (int i = 0; i < wrapper(player).getInventoryHandler().getSlots(); i++) {
            ItemStack stack = wrapper(player).getInventoryHandler().getStackInSlot(i);
            if (stack.is(Items.OAK_PLANKS)) {
                loose += stack.getCount();
            }
        }

        // Sophisticated keeps the grid in the upgrade item itself: reinstalling it must bring all 5 planks back.
        menu.clicked(menu.getFirstUpgradeSlot(), 0, ClickType.PICKUP, player);
        check(menu.getCarried().isEmpty(), "reinstalled");
        CraftingUpgradeContainer again = craftingContainer(menu);
        int inGrid = 0;
        for (int i = 0; i < 9; i++) {
            inGrid += again.getSlots().get(i).getItem().getCount();
        }
        check(loose + inGrid == 5, "5 planks conserved across removal (loose " + loose + ", back in the grid " + inGrid + ")");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sourceBackpackProtection(GameTestHelper helper) {
        ServerPlayer player = playerWithBackpack(helper, "source");
        EmbeddedBackpackMenu menu = open(player, 27);
        Slot source = null;
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() == BACKPACK_SLOT) {
                source = slot;
            }
        }
        check(source != null, "the backpack's own inventory slot appears in the menu");
        check(!source.mayPickup(player), "mayPickup is false for the source backpack slot");
        menu.clicked(source.index, 0, ClickType.PICKUP, player);
        check(menu.getCarried().isEmpty(), "a PICKUP click does not lift the backpack");
        check(player.getInventory().getItem(BACKPACK_SLOT).is(item("backpack")), "the backpack stays in its slot");
        helper.succeed();
    }
}
