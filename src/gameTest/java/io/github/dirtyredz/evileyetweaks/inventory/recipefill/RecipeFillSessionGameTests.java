package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingTableMenus;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.CraftingRecipeLayout;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/** The recipe fill's token domain and request validation: replay, forgery, stale menus, cursor, layouts. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeFillSessionGameTests {
    @GameTest(template = EMPTY)
    public static void tokensAreConsumeOnceAndBoundToTheMenu(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "tokens");
        CraftingMenu menu = RecipeFillFixtures.table(helper, player, 41);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        long token = RecipeFillSessions.publish(player, true);
        check(token != 0, "a crafting table gets a token");
        check(RecipeFillService.execute(player, 41, token + 1000, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "forged token refused");
        check(RecipeFillService.execute(player, 41, token, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "real token fills");
        check(RecipeFillService.execute(player, 41, token, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "replay refused");
        check(menu.getSlot(1).getItem().getCount() == 1, "exactly one batch from one token");

        long next = RecipeFillSessions.publish(player, false);
        check(next != 0 && next != token, "a fresh token follows an attempt");
        check(RecipeFillService.execute(player, 99, next, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "wrong container refused");
        check(RecipeFillService.execute(player, 41, next, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "and that spent the token");

        long reused = RecipeFillSessions.publish(player, false);
        CraftingMenu reopened = new CraftingMenu(41, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))));
        player.containerMenu = reopened;
        check(RecipeFillService.execute(player, 41, reused, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "same id, new menu object refused");
        check(reopened.getSlot(1).getItem().isEmpty(), "nothing written to the new menu");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cursorUnknownAndUnsupportedRefuse(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "refusals");
        CraftingMenu menu = RecipeFillFixtures.table(helper, player, 42);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        var before = RecipeFillFixtures.multiset(player);
        menu.setCarried(new ItemStack(Items.STICK));
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "a carried cursor stack refuses");
        menu.setCarried(ItemStack.EMPTY);
        check(RecipeFillFixtures.fill(player, ResourceLocation.fromNamespaceAndPath("evileye_tweaks", "no_such_recipe"), 1) == RecipeFillOutcome.UNSUPPORTED,
                "unknown recipe refused");
        check(RecipeFillFixtures.fill(player, ResourceLocation.withDefaultNamespace("iron_ingot_from_smelting_iron_ore"), 1) == RecipeFillOutcome.UNSUPPORTED,
                "a non-crafting recipe is never a fill");
        check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 0) == RecipeFillOutcome.UNSUPPORTED, "zero batches refused");
        check(RecipeFillFixtures.multiset(player).equals(before), "no refusal moved anything");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void liveInventoryIsPlannedNotTheSnapshot(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "live");
        RecipeFillFixtures.table(helper, player, 43);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 4));
        long token = RecipeFillSessions.publish(player, true);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 2));
        check(RecipeFillService.execute(player, 43, token, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.MISSING,
                "items moved away after the token are not used");
        check(player.getInventory().getItem(9).getCount() == 2, "nothing duplicated");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sortAndFillTokensAreSeparateDomains(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "domains");
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 8));
        int container = player.containerMenu.containerId;
        long sort = SnapshotSessions.describe(player);
        long fill = RecipeFillSessions.publish(player, true);
        check(fill != 0, "the inventory grid gets a fill token");
        check(RecipeFillService.execute(player, container, fill, ResourceLocation.fromNamespaceAndPath("evileye_tweaks", "no_such_recipe"), 1)
                == RecipeFillOutcome.UNSUPPORTED, "fill token spent on a refused fill");
        if (sort != 0) check(SnapshotSessions.claim(player, container, sort) != null, "spending a fill token leaves the sort/transfer token");
        long next = RecipeFillSessions.publish(player, false);
        check(next != 0 && next != fill, "the fill domain renews its own token");
        check(RecipeFillService.execute(player, container, next, RecipeFillFixtures.STICK, 1) == RecipeFillOutcome.FILLED,
                "claiming the sort session never spent the fill token");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void layoutsMatchTheGrids(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var table = RecipeFillService.recipe(recipes, RecipeFillFixtures.CRAFTING_TABLE);
        var large = CraftingRecipeLayout.of(table, 3, 3);
        check(large != null && large.required(0) && large.required(1) && large.required(3) && large.required(4)
                && !large.required(2) && !large.required(5) && !large.required(8), "2x2 pattern at the top left of a 3x3 grid");
        check(CraftingRecipeLayout.of(table, 2, 2) != null, "fits the 2x2 grid");
        var stick = CraftingRecipeLayout.of(RecipeFillService.recipe(recipes, RecipeFillFixtures.STICK), 2, 2);
        check(stick != null && stick.required(0) && stick.required(2) && !stick.required(1) && !stick.required(3), "1x2 column");
        check(CraftingRecipeLayout.of(RecipeFillService.recipe(recipes, RecipeFillFixtures.CHEST), 2, 2) == null, "3x3 recipe does not fit 2x2");
        var flint = CraftingRecipeLayout.of(RecipeFillService.recipe(recipes, RecipeFillFixtures.FLINT_AND_STEEL), 2, 2);
        check(flint != null && flint.required(0) && flint.required(1) && !flint.required(2), "shapeless ingredients in order");
        check(CraftingRecipeLayout.of(RecipeFillService.recipe(recipes, RecipeFillFixtures.ARMOR_DYE), 3, 3) == null, "special recipe unsupported");
        check(flint.accepts(0, new ItemStack(Items.IRON_INGOT)) && !flint.accepts(0, new ItemStack(Items.FLINT)), "cells test their ingredient");
        ServerPlayer chestPlayer = RecipeFillFixtures.player(helper, "layout_chest");
        var chest = new ChestMenu(MenuType.GENERIC_9x3, 1, chestPlayer.getInventory(), new SimpleContainer(27), 3);
        check(CraftingMenuAccess.of(chestPlayer, chest) == null, "other menus are never fill targets");
        helper.succeed();
    }

    /** Stand-in for a mod's portable crafting menu: a CraftingMenu whose stillValid ignores the (absent) table block. */
    private static final class PortableTable extends CraftingMenu {
        PortableTable(int id, ServerPlayer player, ContainerLevelAccess access) {
            super(id, player.getInventory(), access);
        }

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }
    }

    @GameTest(template = EMPTY)
    public static void craftingTableSubclassesNeedToBeNamed(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "portable");
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        // No table block anywhere: vanilla's own stillValid would refuse, this subclass keeps itself open like Ars's.
        PortableTable menu = new PortableTable(44, player, ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))));
        player.containerMenu = menu;
        check(menu.stillValid(player), "the stand-in stays valid without a table block");
        check(CraftingMenuAccess.of(player, menu) == null, "an unnamed CraftingMenu subclass is not a fill target");
        check(RecipeFillSessions.publish(player, true) == 0, "and publishes no state");

        CraftingTableMenus.allow(PortableTable.class.getName());
        long token = RecipeFillSessions.publish(player, true);
        check(CraftingMenuAccess.of(player, menu) != null, "a named subclass is a fill target");
        check(token != 0, "and publishes state");
        check(RecipeFillService.execute(player, 44, token, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "and fills");
        check(menu.getSlot(1).getItem().getCount() == 1, "into its grid");

        long next = RecipeFillSessions.publish(player, false);
        player.containerMenu = player.inventoryMenu;
        check(RecipeFillService.execute(player, 44, next, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE,
                "a closed menu is never filled");
        helper.succeed();
    }
}
