package io.github.dirtyredz.evileyetweaks.inventory.furnace;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.FurnaceSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.multiset;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/**
 * Real furnace, smoker and blast-furnace menus driven through {@code clicked(QUICK_MOVE)}, the same
 * path a shift-click takes. A test-only data pack recipe makes coal smeltable in all three, so a
 * shift-click would normally prefer the input slot; forced fuel must win.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FurnaceRoutingGameTests {
    private static final String DISABLED = "evileye_tweaks_furnace_disabled";
    /** Menu index of player inventory slot 9 (the first main-inventory slot). */
    private static final int FIRST_MAIN = AbstractFurnaceMenu.SLOT_COUNT;
    /** Menu index of hotbar slot 0. */
    private static final int FIRST_HOTBAR = AbstractFurnaceMenu.SLOT_COUNT + 27;
    private static int nextMenuId = 200;

    private FurnaceRoutingGameTests() {
    }

    private static AbstractFurnaceMenu open(GameTestHelper helper, ServerPlayer player, Block block) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, block);
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(relative);
        AbstractFurnaceMenu menu = (AbstractFurnaceMenu) furnace.createMenu(nextMenuId++, player.getInventory(), player);
        check(menu != null, "furnace menu did not open");
        player.containerMenu = menu;
        return menu;
    }

    private static void shiftClick(AbstractFurnaceMenu menu, ServerPlayer player, int index) {
        menu.clicked(index, 0, ClickType.QUICK_MOVE, player);
    }

    private static void expect(AbstractFurnaceMenu menu, int slot, Item item, int count, String what) {
        ItemStack stack = menu.getSlot(slot).getItem();
        int actual = stack.is(item) ? stack.getCount() : (stack.isEmpty() ? 0 : -1);
        check(actual == count, what + ": expected " + count + " " + item + " but found " + stack);
    }

    private static void conserved(Map<String, Integer> before, AbstractFurnaceMenu menu) {
        Map<String, Integer> after = multiset(menu);
        check(before.equals(after), "items not conserved: before " + before + " after " + after);
    }

    private static void coalGoesToFuel(GameTestHelper helper, Block block, String name, String recipe) {
        ServerPlayer player = player(helper, name);
        AbstractFurnaceMenu menu = open(helper, player, block);
        check(helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, recipe)).isPresent(),
                "test recipe " + recipe + " is missing");
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 16));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        expect(menu, AbstractFurnaceMenu.FUEL_SLOT, Items.COAL, 16, "fuel slot");
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.COAL, 0, "input slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void coalGoesToFuelInFurnace(GameTestHelper helper) {
        coalGoesToFuel(helper, Blocks.FURNACE, "furnace", "test_coal_smelting");
    }

    @GameTest(template = EMPTY)
    public static void coalGoesToFuelInSmoker(GameTestHelper helper) {
        coalGoesToFuel(helper, Blocks.SMOKER, "smoker", "test_coal_smoking");
    }

    @GameTest(template = EMPTY)
    public static void coalGoesToFuelInBlastFurnace(GameTestHelper helper) {
        coalGoesToFuel(helper, Blocks.BLAST_FURNACE, "blast", "test_coal_blasting");
    }

    @GameTest(template = EMPTY)
    public static void charcoalFromHotbarGoesToFuel(GameTestHelper helper) {
        ServerPlayer player = player(helper, "hotbar");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        player.getInventory().setItem(0, new ItemStack(Items.CHARCOAL, 5));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_HOTBAR);
        expect(menu, AbstractFurnaceMenu.FUEL_SLOT, Items.CHARCOAL, 5, "fuel slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void partialFuelSlotFillsThenOverflowsToInput(GameTestHelper helper) {
        ServerPlayer player = player(helper, "partial");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).set(new ItemStack(Items.COAL, 60));
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 16));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        // Four top the fuel slot up; once it is full the menu's normal smelting preference takes the rest.
        expect(menu, AbstractFurnaceMenu.FUEL_SLOT, Items.COAL, 64, "fuel slot");
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.COAL, 12, "input slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void fullFuelSlotKeepsSmeltingPreference(GameTestHelper helper) {
        ServerPlayer player = player(helper, "full");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).set(new ItemStack(Items.COAL, 64));
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 8));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.COAL, 8, "input slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void differentFuelKeepsSmeltingPreference(GameTestHelper helper) {
        ServerPlayer player = player(helper, "different");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).set(new ItemStack(Items.CHARCOAL, 3));
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 8));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.COAL, 8, "input slot");
        expect(menu, AbstractFurnaceMenu.FUEL_SLOT, Items.CHARCOAL, 3, "fuel slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void componentMismatchMovesNothingAndLosesNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, "components");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        ItemStack named = new ItemStack(Items.COAL, 10);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky coal"));
        menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).set(named);
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 5));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        // Same item, so routing prefers fuel; the merge refuses the component mismatch and nothing moves.
        check(ItemStack.isSameItemSameComponents(menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).getItem(), named)
                && menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).getItem().getCount() == 10, "named fuel changed");
        check(player.getInventory().getItem(9).is(Items.COAL) && player.getInventory().getItem(9).getCount() == 5,
                "plain coal should stay in the inventory");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void untaggedLogKeepsVanillaRouting(GameTestHelper helper) {
        ServerPlayer player = player(helper, "log");
        AbstractFurnaceMenu furnace = open(helper, player, Blocks.FURNACE);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_LOG, 4));
        Map<String, Integer> before = multiset(furnace);
        shiftClick(furnace, player, FIRST_MAIN);
        // Logs are fuel and smeltable (charcoal) but not forced: they still go to the input.
        expect(furnace, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.OAK_LOG, 4, "input slot");
        expect(furnace, AbstractFurnaceMenu.FUEL_SLOT, Items.OAK_LOG, 0, "fuel slot");
        conserved(before, furnace);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nonFuelKeepsVanillaRouting(GameTestHelper helper) {
        ServerPlayer player = player(helper, "nonfuel");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        player.getInventory().setItem(9, new ItemStack(Items.RAW_IRON, 7));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.RAW_IRON, 7, "input slot");
        conserved(before, menu);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void resultExtractionIsUnchanged(GameTestHelper helper) {
        ServerPlayer player = player(helper, "result");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        menu.getSlot(AbstractFurnaceMenu.RESULT_SLOT).set(new ItemStack(Items.CHARCOAL, 6));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, AbstractFurnaceMenu.RESULT_SLOT);
        expect(menu, AbstractFurnaceMenu.RESULT_SLOT, Items.CHARCOAL, 0, "result slot");
        expect(menu, AbstractFurnaceMenu.FUEL_SLOT, Items.CHARCOAL, 0, "fuel slot");
        check(player.getInventory().countItem(Items.CHARCOAL) == 6, "result should reach the inventory");
        conserved(before, menu);
        helper.succeed();
    }

    @BeforeBatch(batch = DISABLED)
    public static void disableRouting(ServerLevel level) {
        TweaksConfig.applyFurnace(new FurnaceSettings(false));
    }

    @AfterBatch(batch = DISABLED)
    public static void restoreRouting(ServerLevel level) {
        TweaksConfig.reload();
    }

    @GameTest(template = EMPTY, batch = DISABLED)
    public static void disabledFeatureKeepsSmeltingPreference(GameTestHelper helper) {
        ServerPlayer player = player(helper, "disabled");
        AbstractFurnaceMenu menu = open(helper, player, Blocks.FURNACE);
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 16));
        Map<String, Integer> before = multiset(menu);
        shiftClick(menu, player, FIRST_MAIN);
        expect(menu, AbstractFurnaceMenu.INGREDIENT_SLOT, Items.COAL, 16, "input slot");
        conserved(before, menu);
        helper.succeed();
    }
}
