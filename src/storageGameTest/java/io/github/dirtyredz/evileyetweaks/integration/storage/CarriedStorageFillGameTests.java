package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillOutcome;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillService;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import shetiphian.enderchests.common.misc.StackHelper;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in storage contract for the recipe fill ({@code -PstorageContractTests}): the real Sophisticated backpack and
 * EnderChests Pouch adapters as carried ingredient sources. Selection, never-initialised storage, the carrier lock,
 * withdrawal through the backpack's bulk write, the Pouch's vanilla ender backing and no Bag fallback.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CarriedStorageFillGameTests {
    private static final ResourceLocation CRAFTING_TABLE = ResourceLocation.withDefaultNamespace("crafting_table");
    private static final int BACKPACK_SLOT = 20;
    private static final int POUCH_SLOT = 21;

    private CarriedStorageFillGameTests() {
    }

    private static Item item(String namespace, String path) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        check(item != Items.AIR, namespace + ":" + path + " is registered");
        return item;
    }

    private static ServerPlayer atTable(GameTestHelper helper, String name, int containerId) {
        ServerPlayer player = GameTestFixtures.player(helper, "carried_" + name);
        player.getEnderChestInventory().clearContent();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CRAFTING_TABLE);
        player.containerMenu = new CraftingMenu(containerId, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos)));
        return player;
    }

    private static RecipeFillOutcome fill(ServerPlayer player) {
        long token = RecipeFillSessions.publish(player, true);
        return RecipeFillService.execute(player, player.containerMenu.containerId, token, CRAFTING_TABLE, 1);
    }

    @GameTest(template = EMPTY)
    public static void unopenedBackpackIsNeverInitialised(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "fresh", 61);
        ItemStack backpack = new ItemStack(item("sophisticatedbackpacks", "backpack"));
        player.getInventory().setItem(BACKPACK_SLOT, backpack);
        List<CarriedIngredientSource> sources = CarriedIngredientSources.bind(player);
        check(sources.isEmpty(), "a backpack that never had contents is no source");
        check(!backpack.has(ModCoreDataComponents.STORAGE_UUID.get()), "binding did not create storage");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void backpackGivesIngredientsAndKeepsItsPlace(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "backpack", 62);
        ItemStack backpack = new ItemStack(item("sophisticatedbackpacks", "backpack"));
        player.getInventory().setItem(BACKPACK_SLOT, backpack);
        var handler = BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT)).getInventoryHandler();
        handler.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 3));
        handler.setStackInSlot(1, new ItemStack(Items.OAK_PLANKS, 2));
        check(player.getInventory().getItem(BACKPACK_SLOT).has(ModCoreDataComponents.STORAGE_UUID.get()), "the backpack now has storage");
        List<CarriedIngredientSource> sources = CarriedIngredientSources.bind(player);
        check(sources.size() == 1 && sources.get(0).carrierInventorySlot() == BACKPACK_SLOT, "the carried backpack binds, carrier locked");
        check(fill(player) == RecipeFillOutcome.FILLED, "external-only fill from the backpack");
        check(handler.getStackInSlot(0).isEmpty() && handler.getStackInSlot(1).getCount() == 1, "four planks withdrawn in slot order");
        check(player.getInventory().getItem(BACKPACK_SLOT).is(item("sophisticatedbackpacks", "backpack")), "backpack stays where it was");
        check(player.containerMenu.getSlot(0).getItem().is(Items.CRAFTING_TABLE), "result recomputed");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pouchUsesTheVanillaEnderInventoryAndBagsAreIgnored(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "pouch", 63);
        player.getInventory().setItem(POUCH_SLOT, new ItemStack(item("enderchests", "ender_pouch")));
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 5));
        check(fill(player) == RecipeFillOutcome.FILLED, "fill from the pouch");
        check(player.getEnderChestInventory().getItem(0).getCount() == 1, "four planks left the ender inventory");
        check(player.getInventory().getItem(POUCH_SLOT).is(item("enderchests", "ender_pouch")), "pouch untouched");

        ServerPlayer bagged = atTable(helper, "bag", 64);
        bagged.getInventory().setItem(POUCH_SLOT, StackHelper.setLink(new ItemStack(item("enderchests", "ender_bag")), "redz_fill", bagged.getStringUUID()));
        bagged.getEnderChestInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 5));
        check(CarriedIngredientSources.bind(bagged).isEmpty(), "an Ender Bag is never a recipe source");
        check(fill(bagged) == RecipeFillOutcome.MISSING, "and the pouch-less ender inventory is not reached");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void inventoryBackpackAndPouchTogether(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "together", 65);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 1));
        player.getInventory().setItem(BACKPACK_SLOT, new ItemStack(item("sophisticatedbackpacks", "backpack")));
        var handler = BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT)).getInventoryHandler();
        handler.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 1));
        player.getInventory().setItem(POUCH_SLOT, new ItemStack(item("enderchests", "ender_pouch")));
        player.getEnderChestInventory().setItem(3, new ItemStack(Items.OAK_PLANKS, 10));
        check(fill(player) == RecipeFillOutcome.FILLED, "fill across all three");
        check(player.getInventory().getItem(9).isEmpty() && handler.getStackInSlot(0).isEmpty(), "inventory, then backpack");
        check(player.getEnderChestInventory().getItem(3).getCount() == 8, "then the pouch for the rest");
        helper.succeed();
    }
}
