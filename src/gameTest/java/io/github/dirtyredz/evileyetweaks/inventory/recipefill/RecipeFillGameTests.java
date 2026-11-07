package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.PanelTestPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/** Real crafting grids (table, inventory, equipment panel) filled from the player inventory: contents, results, refusals. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeFillGameTests {
    @GameTest(template = EMPTY)
    public static void tableFillsFromInventoryAndRecomputesResult(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "table");
        var menu = RecipeFillFixtures.table(helper, player, 31);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 10));
        var before = RecipeFillFixtures.multiset(player);
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "table fill committed");
        for (int slot : new int[]{1, 2, 4, 5}) check(menu.getSlot(slot).getItem().is(Items.OAK_PLANKS) && menu.getSlot(slot).getItem().getCount() == 1, "2x2 pattern at the top left: " + slot);
        for (int slot : new int[]{3, 6, 7, 8, 9}) check(menu.getSlot(slot).getItem().isEmpty(), "rest of the grid empty: " + slot);
        check(player.getInventory().getItem(9).getCount() == 6, "four planks withdrawn");
        check(menu.getSlot(0).getItem().is(Items.CRAFTING_TABLE), "result recomputed: " + menu.getSlot(0).getItem());
        check(RecipeFillFixtures.multiset(player).equals(before), "nothing crafted, created or lost");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void repeatedPlusAndMax(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "repeat");
        var menu = RecipeFillFixtures.table(helper, player, 32);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS, 64));
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "first plus");
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "second plus");
        check(menu.getSlot(1).getItem().getCount() == 2, "ordinary plus adds one batch to a matching grid");
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, RecipeFillRequestPayload.MAX) == RecipeFillOutcome.FILLED, "shift fill");
        check(menu.getSlot(1).getItem().getCount() == 32, "128 planks fill 32 batches: " + menu.getSlot(1).getItem());
        check(player.getInventory().countItem(Items.OAK_PLANKS) == 0, "every plank in the grid");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void inventoryGridFillsTwoByTwoOnly(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "inventory");
        player.getInventory().setItem(0, new ItemStack(Items.BIRCH_PLANKS, 3));
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.STICK, 1) == RecipeFillOutcome.FILLED, "stick fill in the 2x2 grid");
        var menu = player.inventoryMenu;
        check(menu.getSlot(1).getItem().is(Items.BIRCH_PLANKS) && menu.getSlot(3).getItem().is(Items.BIRCH_PLANKS), "column at the left");
        check(menu.getSlot(0).getItem().is(Items.STICK), "result is sticks");
        check(player.getInventory().getItem(0).getCount() == 1, "hotbar plank used");
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CHEST, 1) == RecipeFillOutcome.UNSUPPORTED, "3x3 recipe refused in 2x2");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void equipmentGridFillsAndIgnoresArmour(GameTestHelper helper) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, "fill_equipment");
        check(EquipmentMenus.open(player) && player.containerMenu instanceof EquipmentMenu, "equipment menu open");
        player.getInventory().setItem(12, new ItemStack(Items.IRON_INGOT));
        player.getInventory().setItem(13, new ItemStack(Items.FLINT));
        player.getInventory().offhand.set(0, new ItemStack(Items.FLINT, 5));
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.FLINT_AND_STEEL, 1) == RecipeFillOutcome.FILLED, "shapeless fill");
        var menu = player.containerMenu;
        check(menu.getSlot(EquipmentSlotLayout.CRAFT_START).getItem().is(Items.IRON_INGOT), "first ingredient in first cell");
        check(menu.getSlot(EquipmentSlotLayout.CRAFT_START + 1).getItem().is(Items.FLINT), "second ingredient in second cell");
        check(player.getInventory().offhand.get(0).getCount() == 5, "offhand is never an ingredient source");
        check(menu.getSlot(EquipmentSlotLayout.RESULT).getItem().is(Items.FLINT_AND_STEEL), "result recomputed");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mismatchedGridIsDisplacedOrRefused(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "displace");
        var menu = RecipeFillFixtures.table(helper, player, 33);
        menu.getSlot(9).set(new ItemStack(Items.DIRT, 3));
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 4));
        var before = RecipeFillFixtures.multiset(player);
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "fill with displacement");
        check(menu.getSlot(9).getItem().isEmpty(), "dirt left the grid");
        check(player.getInventory().countItem(Items.DIRT) == 3, "dirt returned to the inventory");
        check(RecipeFillFixtures.multiset(player).equals(before), "conserved");

        ServerPlayer full = RecipeFillFixtures.player(helper, "full");
        var fullMenu = RecipeFillFixtures.table(helper, full, 34);
        fullMenu.getSlot(9).set(new ItemStack(Items.DIRT, 3));
        for (int i = 0; i < 36; i++) full.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        full.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        var fullBefore = RecipeFillFixtures.multiset(full);
        check(RecipeFillFixtures.fill(full, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.NO_SPACE,
                "dirt cannot go anywhere");
        check(RecipeFillFixtures.multiset(full).equals(fullBefore) && fullMenu.getSlot(9).getItem().getCount() == 3, "refusal changed nothing");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void missingIngredientsRefuseWithoutChange(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "missing");
        RecipeFillFixtures.table(helper, player, 35);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 3));
        var before = RecipeFillFixtures.multiset(player);
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.MISSING, "three planks are not four");
        check(RecipeFillFixtures.multiset(player).equals(before), "nothing moved");
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.ARMOR_DYE, 1) == RecipeFillOutcome.UNSUPPORTED, "special recipes keep the viewer's handling");
        helper.succeed();
    }
}
