package io.github.dirtyredz.evileyetweaks.inventory.transfer;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.actions.PlainStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MenuTransfersGameTests {
    private record Fixture(ServerPlayer player, ChestMenu menu, SimpleContainer chest) { }
    private static Fixture open(GameTestHelper helper, String name) {
        var player = GameTestFixtures.player(helper, "transfer_" + name);
        var chest = new SimpleContainer(27);
        var menu = new ChestMenu(MenuType.GENERIC_9x3, 12, player.getInventory(), chest, 3);
        player.containerMenu = menu;
        return new Fixture(player, menu, chest);
    }

    @GameTest(template = EMPTY)
    public static void matchingAndAllConserveBothDirections(GameTestHelper helper) {
        for (boolean toPlayer : new boolean[]{false, true}) {
            for (var mode : TransferMode.values()) {
                var f = open(helper, "modes_" + toPlayer + "_" + mode);
                var from = toPlayer ? f.chest() : f.player().getInventory();
                var to = toPlayer ? f.player().getInventory() : f.chest();
                int source = toPlayer ? 0 : 9, target = toPlayer ? 9 : 0;
                var named = new ItemStack(Items.STONE, 5);
                named.set(DataComponents.CUSTOM_NAME, Component.literal("Separate"));
                from.setItem(source, new ItemStack(Items.STONE, 12));
                from.setItem(source + 1, new ItemStack(Items.DIAMOND, 7));
                from.setItem(source + 2, named);
                to.setItem(target + 1, new ItemStack(Items.STONE, 60));
                var before = GameTestFixtures.multiset(f.menu());
                long token = SnapshotSessions.describe(f.player());
                check(MenuTransfers.execute(f.player(), 12, token, toPlayer, mode), "mode request committed");
                check(from.getItem(source).isEmpty(), "matching stone moved");
                check(to.getItem(target + 1).getCount() == 64, "existing stack topped up first");
                check(to.getItem(target).getCount() == 8, "matching overflow uses empty slot");
                check(from.getItem(source + 1).isEmpty() == (mode == TransferMode.ALL), "unmatched item moves only in ALL");
                check(from.getItem(source + 2).isEmpty() == (mode == TransferMode.ALL), "different components move only in ALL");
                check(GameTestFixtures.multiset(f.menu()).equals(before), "every item and component conserved");
                check(!MenuTransfers.execute(f.player(), 12, token, toPlayer, mode), "mode request replay rejected");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bothDirectionsConserveFullComponentsAndNeverTouchHotbar(GameTestHelper helper) {
        var f = open(helper, "directions");
        var named = new ItemStack(Items.STONE, 63);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Separate"));
        f.chest().setItem(0, named);
        f.chest().setItem(1, new ItemStack(Items.STONE, 32));
        f.player().getInventory().setItem(0, new ItemStack(Items.DIAMOND, 4));
        f.player().getInventory().setItem(9, new ItemStack(Items.STONE, 60));
        var before = GameTestFixtures.multiset(f.menu());
        long token = SnapshotSessions.describe(f.player());
        check(token != 0, "plain chest classified");
        check(MenuTransfers.execute(f.player(), 12, token, true), "container to main committed");
        check(f.chest().isEmpty(), "chest emptied");
        check(f.player().getInventory().getItem(9).getCount() == 64, "compatible stack merged first");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "full components conserved");
        check(!MenuTransfers.execute(f.player(), 12, token, true), "replayed token rejected");
        token = SnapshotSessions.describe(f.player());
        check(MenuTransfers.execute(f.player(), 12, token, false), "main to container committed");
        check(f.player().getInventory().getItem(0).getCount() == 4, "hotbar fixed in both directions");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "reverse conserves full contents");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void closingRevokesTokenEvenWhenSameMenuObjectIsReused(GameTestHelper helper) {
        var f = open(helper, "close");
        f.chest().setItem(0, new ItemStack(Items.DIAMOND, 12));
        long token = SnapshotSessions.describe(f.player());
        var before = GameTestFixtures.multiset(f.menu());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                new net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close(f.player(), f.menu()));
        check(!MenuTransfers.execute(f.player(), 12, token, true), "close must immediately revoke the token");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "closed session cannot mutate storage");
        long next = SnapshotSessions.describe(f.player());
        check(next != 0 && next != token, "reopened menu gets a fresh token even with unchanged contents");
        check(MenuTransfers.execute(f.player(), 12, next, true), "fresh session still works");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void partialFitKeepsLeftoversInOriginalSlot(GameTestHelper helper) {
        var f = open(helper, "partial");
        for (int i = 9; i < 36; i++) f.player().getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        f.player().getInventory().setItem(9, new ItemStack(Items.STONE, 60));
        f.chest().setItem(4, new ItemStack(Items.STONE, 32));
        f.chest().setItem(5, new ItemStack(Items.DIAMOND, 8));
        var before = GameTestFixtures.multiset(f.menu());
        check(MenuTransfers.execute(f.player(), 12, SnapshotSessions.describe(f.player()), true), "partial action accepted");
        check(f.chest().getItem(4).getCount() == 28, "leftovers remain in original source");
        check(f.chest().getItem(5).getCount() == 8, "no room leaves other source untouched");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "no loss with full inventory");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void staleSnapshotWrongMenuAndCursorRejectWithoutPartialWrites(GameTestHelper helper) {
        var f = open(helper, "stale");
        f.chest().setItem(0, new ItemStack(Items.STONE, 7));
        long token = SnapshotSessions.describe(f.player());
        f.chest().getItem(0).shrink(1);
        var before = GameTestFixtures.multiset(f.menu());
        check(!MenuTransfers.execute(f.player(), 12, token, true), "concurrent storage change rejected");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "stale reject unchanged");
        token = SnapshotSessions.describe(f.player());
        check(!MenuTransfers.execute(f.player(), 99, token, true), "wrong container rejected");
        token = SnapshotSessions.describe(f.player());
        f.menu().setCarried(new ItemStack(Items.APPLE));
        var cursorBefore = GameTestFixtures.multiset(f.menu());
        check(!MenuTransfers.execute(f.player(), 12, token, true), "cursor rejected");
        check(GameTestFixtures.multiset(f.menu()).equals(cursorBefore), "cursor rejection unchanged");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sharedChestSecondPlayerRejectsFirstPlayersOldSnapshot(GameTestHelper helper) {
        var f = open(helper, "first");
        var second = GameTestFixtures.player(helper, "transfer_second");
        second.containerMenu = new ChestMenu(MenuType.GENERIC_9x3, 12, second.getInventory(), f.chest(), 3);
        f.chest().setItem(0, new ItemStack(Items.DIAMOND, 20));
        long firstToken = SnapshotSessions.describe(f.player());
        long secondToken = SnapshotSessions.describe(second);
        check(MenuTransfers.execute(second, 12, secondToken, true), "second player moved shared contents");
        check(!MenuTransfers.execute(f.player(), 12, firstToken, true), "first player's snapshot now stale");
        check(f.chest().isEmpty() && f.player().getInventory().isEmpty(), "no duplication in first inventory");
        check(second.getInventory().getItem(9).getCount() == 20, "exactly one destination owns diamonds");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void restrictedSlotsAndUnknownBackingsFailClosed(GameTestHelper helper) {
        var f = open(helper, "restricted");
        f.chest().setItem(0, new ItemStack(Items.DIAMOND, 12));
        long token = SnapshotSessions.describe(f.player());
        f.menu().slots.set(0, new Slot(f.chest(), 0, 0, 0) {
            @Override public boolean mayPickup(net.minecraft.world.entity.player.Player player) { return false; }
        });
        var before = GameTestFixtures.multiset(f.menu());
        check(!MenuTransfers.execute(f.player(), 12, token, true), "changed restricted topology rejected");
        check(GameTestFixtures.multiset(f.menu()).equals(before), "restricted rejection unchanged");
        check(SnapshotSessions.describe(f.player()) == 0, "unsupported slot never grants capability");
        check(PlainStorageMenu.classify(f.player(), List.of()) == null, "empty denylist cannot enable unknown slots");
        f.player().containerMenu = new ChestMenu(MenuType.GENERIC_9x3, 13, f.player().getInventory(), new SimpleContainer(27) { }, 3);
        check(SnapshotSessions.describe(f.player()) == 0, "unknown backing subclass refused");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void doubleChestValidatesBothHalvesAndRejectsAliasing(GameTestHelper helper) {
        var f = open(helper, "double");
        var left = new SimpleContainer(27);
        var right = new SimpleContainer(27);
        left.setItem(0, new ItemStack(Items.DIAMOND, 3));
        right.setItem(26, new ItemStack(Items.APPLE, 5));
        f.player().containerMenu = new ChestMenu(MenuType.GENERIC_9x6, 15, f.player().getInventory(),
                new net.minecraft.world.CompoundContainer(left, right), 6);
        var before = GameTestFixtures.multiset(f.player().containerMenu);
        check(MenuTransfers.execute(f.player(), 15, SnapshotSessions.describe(f.player()), true), "double chest committed");
        check(left.isEmpty() && right.isEmpty(), "both physical halves emptied");
        check(GameTestFixtures.multiset(f.player().containerMenu).equals(before), "all double chest contents conserved");
        f.player().containerMenu = new ChestMenu(MenuType.GENERIC_9x6, 16, f.player().getInventory(),
                new net.minecraft.world.CompoundContainer(left, left), 6);
        check(SnapshotSessions.describe(f.player()) == 0, "aliased compound never accepted");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void shulkerPlacementFilterPreservesNestedBoxSource(GameTestHelper helper) {
        var f = open(helper, "shulker");
        f.player().containerMenu = new net.minecraft.world.inventory.ShulkerBoxMenu(19, f.player().getInventory(), f.chest());
        f.player().getInventory().setItem(9, new ItemStack(Items.SHULKER_BOX));
        f.player().getInventory().setItem(10, new ItemStack(Items.APPLE, 5));
        var before = GameTestFixtures.multiset(f.player().containerMenu);
        check(MenuTransfers.execute(f.player(), 19, SnapshotSessions.describe(f.player()), false), "filtered shulker action accepted");
        check(f.player().getInventory().getItem(9).is(Items.SHULKER_BOX), "nested box remains in original source");
        check(f.chest().getItem(0).is(Items.APPLE), "permitted stack moved");
        check(GameTestFixtures.multiset(f.player().containerMenu).equals(before), "filter preserves all stacks");
        helper.succeed();
    }
}
