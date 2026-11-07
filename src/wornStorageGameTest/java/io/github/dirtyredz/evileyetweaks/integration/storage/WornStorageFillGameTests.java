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
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in worn-storage contract ({@code -PstorageContractTests -PcuriosContractTests}): the recipe fill with the real
 * Sophisticated backpack in Curios' {@code back} slot and the real Ender Pouch in a {@code belt} slot, the way the pack
 * carries them. Neither is in the main inventory.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WornStorageFillGameTests {
    private static final ResourceLocation CRAFTING_TABLE = ResourceLocation.withDefaultNamespace("crafting_table");

    private WornStorageFillGameTests() {
    }

    private static Item item(String namespace, String path) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        check(item != Items.AIR, namespace + ":" + path + " is registered");
        return item;
    }

    /**
     * Sophisticated finds Curios-worn backpacks through an identifier set it refreshes at most every 100 game ticks and
     * never before tick 99; a fresh test world is younger than that, so age it like a played world.
     */
    private static void agedWorld(GameTestHelper helper) {
        if (helper.getLevel().getLevelData() instanceof net.minecraft.world.level.storage.ServerLevelData data && data.getGameTime() < 1000) {
            data.setGameTime(1_000_000L);
        }
    }

    private static ServerPlayer atTable(GameTestHelper helper, String name, int containerId) {
        agedWorld(helper);
        ServerPlayer player = GameTestFixtures.player(helper, "worn_" + name);
        player.getEnderChestInventory().clearContent();
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> inventory.getCurios().values().forEach(handler -> {
            for (int i = 0; i < handler.getSlots(); i++) handler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
        }));
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CRAFTING_TABLE);
        player.containerMenu = new CraftingMenu(containerId, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos)));
        return player;
    }

    private static void wear(ServerPlayer player, String identifier, ItemStack stack) {
        var handler = CuriosApi.getCuriosInventory(player).flatMap(inventory -> inventory.getStacksHandler(identifier)).orElse(null);
        check(handler != null && handler.getSlots() > 0, "the player has a '" + identifier + "' curio slot");
        handler.getStacks().setStackInSlot(0, stack);
    }

    private static RecipeFillOutcome fill(ServerPlayer player) {
        long token = RecipeFillSessions.publish(player, true);
        return RecipeFillService.execute(player, player.containerMenu.containerId, token, CRAFTING_TABLE, 1);
    }

    private static ItemStack ironBackpack() {
        ItemStack backpack = new ItemStack(item("sophisticatedbackpacks", "iron_backpack"));
        // The pack's Iron backpack: 54 inventory slots (dumped from the owner's player data).
        backpack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 54);
        BackpackWrapper.fromStack(backpack).getInventoryHandler();
        return backpack;
    }

    @GameTest(template = EMPTY)
    public static void wornBackpackGivesIngredients(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "backpack", 71);
        ItemStack backpack = ironBackpack();
        wear(player, "back", backpack);
        var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
        handler.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 3));
        handler.setStackInSlot(1, new ItemStack(Items.OAK_PLANKS, 2));
        List<CarriedIngredientSource> sources = CarriedIngredientSources.bind(player);
        check(sources.size() == 1, "the worn backpack binds: " + sources.size());
        check(fill(player) == RecipeFillOutcome.FILLED, "fill from the worn backpack");
        check(handler.getStackInSlot(0).isEmpty() && handler.getStackInSlot(1).getCount() == 1, "four planks withdrawn");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void wornPouchGivesIngredients(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "pouch", 72);
        wear(player, "belt", new ItemStack(item("enderchests", "ender_pouch")));
        player.getEnderChestInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 5));
        check(CarriedIngredientSources.bind(player).size() == 1, "the worn pouch binds");
        check(fill(player) == RecipeFillOutcome.FILLED, "fill from the worn pouch");
        check(player.getEnderChestInventory().getItem(0).getCount() == 1, "four planks left the ender inventory");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void wornBackpackAndPouchTogether(GameTestHelper helper) {
        ServerPlayer player = atTable(helper, "both", 73);
        ItemStack backpack = ironBackpack();
        wear(player, "back", backpack);
        wear(player, "belt", new ItemStack(item("enderchests", "ender_pouch")));
        var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
        handler.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 1));
        player.getEnderChestInventory().setItem(3, new ItemStack(Items.OAK_PLANKS, 10));
        List<CarriedIngredientSource> bound = CarriedIngredientSources.bind(player);
        check(bound.size() == 2 && bound.get(0).withdrawable(0), "two sources, backpack first: " + bound.size());
        check(fill(player) == RecipeFillOutcome.FILLED, "fill across the worn backpack and pouch");
        check(handler.getStackInSlot(0).isEmpty() && player.getEnderChestInventory().getItem(3).getCount() == 7,
                "backpack first, then the pouch");
        helper.succeed();
    }
}
