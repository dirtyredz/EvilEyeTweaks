package io.github.dirtyredz.evileyetweaks.inventory.sorting;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.ArrayList;
import java.util.stream.IntStream;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.*;

@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MenuSortingGameTests {
    @GameTest(template = EMPTY)
    public static void chestSortConsolidatesAndRejectsStaleOrInvalidOrder(GameTestHelper helper) {
        var player = GameTestFixtures.player(helper, "sorting_chest");
        var chest = new SimpleContainer(27);
        player.containerMenu = new ChestMenu(MenuType.GENERIC_9x3, 15, player.getInventory(), chest, 3);
        chest.setItem(0, new ItemStack(Items.STONE, 40));
        chest.setItem(1, new ItemStack(Items.DIAMOND, 5));
        chest.setItem(2, new ItemStack(Items.STONE, 30));
        var before = multiset(player.containerMenu);
        var order = new ArrayList<>(IntStream.range(0,27).boxed().toList());
        java.util.Collections.swap(order, 0, 1);
        long token = SnapshotSessions.describe(player);
        check(MenuSorting.sort(player, 15, token, false, order), "valid source permutation committed");
        check(chest.getItem(0).is(Items.DIAMOND) && chest.getItem(1).getCount() == 64 && chest.getItem(2).getCount() == 6, "row-major merge and pack");
        check(before.equals(multiset(player.containerMenu)), "independent complete multiset conserved");
        check(!MenuSorting.sort(player, 15, token, false, order), "replay rejected");
        token = SnapshotSessions.describe(player);
        order.set(1, order.get(0));
        check(!MenuSorting.sort(player, 15, token, false, order), "duplicate indices rejected atomically");
        check(before.equals(multiset(player.containerMenu)), "invalid order unchanged");
        token = SnapshotSessions.describe(player);
        chest.getItem(0).shrink(1);
        var changed = multiset(player.containerMenu);
        check(!MenuSorting.sort(player, 15, token, false, IntStream.range(0,27).boxed().toList()), "stale content rejected");
        check(changed.equals(multiset(player.containerMenu)), "stale attempt untouched");
        helper.succeed();
    }
    @GameTest(template = EMPTY)
    public static void inventorySortLeavesHotbarArmorOffhandAndCraftingFixed(GameTestHelper helper) {
        var player = GameTestFixtures.player(helper, "sorting_inventory");
        player.containerMenu = player.inventoryMenu;
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 15));
        player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 2));
        player.getInventory().setItem(11, new ItemStack(Items.STONE, 20));
        player.getInventory().setItem(0, new ItemStack(Items.APPLE, 3));
        player.getInventory().setItem(40, new ItemStack(Items.TORCH, 7));
        player.inventoryMenu.getSlot(5).set(new ItemStack(Items.DIAMOND_HELMET));
        player.inventoryMenu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS));
        var fixed = player.inventoryMenu.slots.stream().map(s -> s.getItem().copy()).toList();
        var before = multiset(player.containerMenu);
        var order = new ArrayList<>(IntStream.range(9,36).boxed().toList());
        java.util.Collections.swap(order,0,1);
        check(MenuSorting.sort(player, 0, SnapshotSessions.describe(player), true, order), "player main sortable");
        check(player.getInventory().getItem(9).is(Items.DIAMOND) && player.getInventory().getItem(10).getCount() == 35, "player packed");
        for (int i=0;i<fixed.size();i++) if (i<9 || i>=36)
            check(ItemStack.matches(fixed.get(i), player.inventoryMenu.getSlot(i).getItem()), "non-main slot fixed: " + i);
        check(before.equals(multiset(player.containerMenu)), "all backing stacks conserved");
        helper.succeed();
    }
}
