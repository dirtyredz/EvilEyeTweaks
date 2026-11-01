package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.CraftingSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.multiset;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/**
 * Crafting actions against real crafting-table and chest menus, as a client request would trigger them:
 * every test compares the full item multiset (menu, inventory and cursor) where items must be conserved.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CraftingActionGameTests {
    private static final String BATCH = "evileye_tweaks_crafting";
    /** CraftingMenu: 0 result, 1-9 grid, 10-36 main inventory, 37-45 hotbar. */
    private static final int GRID = 1;
    private static final int FIRST_MAIN = 10;
    private static int nextMenuId = 400;

    private CraftingActionGameTests() {
    }

    @AfterBatch(batch = BATCH)
    public static void restore(ServerLevel level) {
        TweaksConfig.reload();
        LastCraft.clearAll();
    }

    /** A crafting table menu bound to a real table, so the menu recomputes its result like in game. */
    private static CraftingMenu table(GameTestHelper helper, ServerPlayer player) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, Blocks.CRAFTING_TABLE);
        CraftingMenu menu = new CraftingMenu(nextMenuId++, player.getInventory(),
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(relative)));
        player.containerMenu = menu;
        return menu;
    }

    private static boolean act(ServerPlayer player, CraftingAction action, int slot) {
        return CraftingActions.perform(player, player.containerMenu.containerId, action, slot);
    }

    private static void put(CraftingMenu menu, int cell, Item item, int count) {
        menu.getSlot(GRID + cell).set(new ItemStack(item, count));
    }

    private static void expect(ItemStack stack, Item item, int count, String what) {
        boolean ok = count == 0 ? stack.isEmpty() : stack.is(item) && stack.getCount() == count;
        check(ok, what + ": expected " + count + " " + item + " but found " + stack);
    }

    private static int countInInventory(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void rotateTurnsTheGridAndKeepsEveryItem(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "rotate");
        CraftingMenu menu = table(helper, player);
        put(menu, 0, Items.STICK, 3);
        put(menu, 1, Items.COAL, 1);
        Map<String, Integer> before = multiset(menu);
        check(act(player, CraftingAction.ROTATE, -1), "rotate rejected");
        expect(menu.getSlot(GRID + 2).getItem(), Items.STICK, 3, "top-left goes to top-right");
        expect(menu.getSlot(GRID + 5).getItem(), Items.COAL, 1, "top-middle goes to middle-right");
        check(before.equals(multiset(menu)), "rotate changed the item totals");
        check(act(player, CraftingAction.ROTATE_COUNTER_CLOCKWISE, -1), "rotate back rejected");
        expect(menu.getSlot(GRID).getItem(), Items.STICK, 3, "counter-clockwise undoes clockwise");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void balanceAndClearConserveItems(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "balance");
        CraftingMenu menu = table(helper, player);
        put(menu, 0, Items.OAK_PLANKS, 10);
        put(menu, 4, Items.OAK_PLANKS, 2);
        Map<String, Integer> before = multiset(menu);
        check(act(player, CraftingAction.BALANCE, -1), "balance rejected");
        expect(menu.getSlot(GRID).getItem(), Items.OAK_PLANKS, 6, "first holder");
        expect(menu.getSlot(GRID + 4).getItem(), Items.OAK_PLANKS, 6, "second holder");
        check(before.equals(multiset(menu)), "balance changed the item totals");
        check(act(player, CraftingAction.CLEAR, -1), "clear rejected");
        for (int cell = 0; cell < 9; cell++) {
            expect(menu.getSlot(GRID + cell).getItem(), Items.OAK_PLANKS, 0, "grid cell " + cell);
        }
        check(countInInventory(player, Items.OAK_PLANKS) == 12, "cleared planks are in the inventory");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void compressCraftsBlocksAndSkipsTheDenylist(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "compress");
        CraftingMenu menu = table(helper, player);
        player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 64));
        player.getInventory().setItem(10, new ItemStack(Items.SAND, 64));
        check(act(player, CraftingAction.COMPRESS_STACK, FIRST_MAIN), "compress rejected");
        check(countInInventory(player, Items.IRON_BLOCK) == 7, "64 ingots make 7 blocks");
        check(countInInventory(player, Items.IRON_INGOT) == 1, "one ingot is left over");
        Map<String, Integer> sand = multiset(menu);
        check(!act(player, CraftingAction.COMPRESS_STACK, FIRST_MAIN + 1), "sand has only the denylisted sandstone recipe");
        check(sand.equals(multiset(menu)), "a refused compress moved items");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void decompressAndCompressAllRoundTrip(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "decompress");
        table(helper, player);
        player.getInventory().setItem(9, new ItemStack(Items.IRON_BLOCK, 2));
        check(act(player, CraftingAction.DECOMPRESS_STACK, FIRST_MAIN), "decompress rejected");
        check(countInInventory(player, Items.IRON_INGOT) == 18, "two blocks make 18 ingots");
        check(countInInventory(player, Items.IRON_BLOCK) == 0, "both blocks used");
        int ingotSlot = -1;
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).is(Items.IRON_INGOT)) {
                ingotSlot = i;
                break;
            }
        }
        int menuSlot = ingotSlot < 9 ? 37 + ingotSlot : FIRST_MAIN + ingotSlot - 9;
        check(act(player, CraftingAction.COMPRESS_ALL, menuSlot), "compress all rejected");
        check(countInInventory(player, Items.IRON_BLOCK) == 2, "all 18 ingots back into 2 blocks");
        check(countInInventory(player, Items.IRON_INGOT) == 0, "no ingot left");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void compressNeedsACraftingGridWhenConfigured(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "chest");
        ChestMenu chest = ChestMenu.threeRows(nextMenuId++, player.getInventory());
        player.containerMenu = chest;
        player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 9));
        int slot = 27; // first main-inventory slot below a three-row chest
        check(!act(player, CraftingAction.COMPRESS_STACK, slot), "compress ran without a crafting grid");
        TweaksConfig.applyCrafting(new CraftingSettings(true, false, CraftingSettings.DEFAULT.compressDenylist()));
        check(act(player, CraftingAction.COMPRESS_STACK, slot), "compress refused with the grid requirement off");
        check(countInInventory(player, Items.IRON_BLOCK) == 1, "nine ingots make a block");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void rightClickCraftsAFullStackOntoTheCursor(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "stack");
        CraftingMenu menu = table(helper, player);
        put(menu, 0, Items.OAK_PLANKS, 20);
        put(menu, 3, Items.OAK_PLANKS, 20);
        menu.slotsChanged(menu.getSlot(GRID).container);
        check(act(player, CraftingAction.CRAFT_STACK, 0), "craft stack rejected");
        expect(menu.getCarried(), Items.STICK, 64, "cursor holds a full stack");
        expect(menu.getSlot(GRID).getItem(), Items.OAK_PLANKS, 4, "16 crafts used 16 planks per cell");
        check(!act(player, CraftingAction.CRAFT_STACK, 5), "stack crafting only from the result slot");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void refillLastRebuildsTheLastPattern(GameTestHelper helper) {
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        ServerPlayer player = player(helper, "refill");
        CraftingMenu menu = table(helper, player);
        put(menu, 0, Items.OAK_PLANKS, 1);
        put(menu, 3, Items.OAK_PLANKS, 1);
        menu.slotsChanged(menu.getSlot(GRID).container);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        expect(menu.getCarried(), Items.STICK, 4, "crafted sticks");
        menu.setCarried(ItemStack.EMPTY);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 10));
        check(act(player, CraftingAction.REFILL_LAST, -1), "refill rejected");
        expect(menu.getSlot(GRID).getItem(), Items.OAK_PLANKS, 1, "cell 0 refilled with one");
        expect(menu.getSlot(GRID + 3).getItem(), Items.OAK_PLANKS, 1, "cell 3 refilled with one");
        check(act(player, CraftingAction.REFILL_LAST_STACK, -1), "stack refill rejected");
        expect(menu.getSlot(GRID).getItem(), Items.OAK_PLANKS, 5, "remaining planks split over the pattern");
        expect(menu.getSlot(GRID + 3).getItem(), Items.OAK_PLANKS, 5, "remaining planks split over the pattern");
        check(countInInventory(player, Items.OAK_PLANKS) == 0, "every plank moved into the grid");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void staleOrDisabledRequestsDoNothing(GameTestHelper helper) {
        TweaksConfig.applyCrafting(new CraftingSettings(false, true, CraftingSettings.DEFAULT.compressDenylist()));
        ServerPlayer player = player(helper, "stale");
        CraftingMenu menu = table(helper, player);
        put(menu, 0, Items.STICK, 3);
        check(!act(player, CraftingAction.ROTATE, -1), "disabled crafting actions still ran");
        TweaksConfig.applyCrafting(CraftingSettings.DEFAULT);
        check(!CraftingActions.perform(player, menu.containerId + 1, CraftingAction.ROTATE, -1), "stale container id accepted");
        expect(menu.getSlot(GRID).getItem(), Items.STICK, 3, "grid untouched");
        helper.succeed();
    }
}
