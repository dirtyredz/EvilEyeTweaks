package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicReference;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Grid, player inventory and carried storage together, through test sources registered on the real port (the default
 * GameTest run has no storage mod): priority order, exact conservation, withdrawal-only storage, protected carriers,
 * aliases and the commit boundary.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombinedRecipeFillGameTests {
    @GameTest(template = EMPTY)
    public static void gridPlayerBackpackAndPouchTogether(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "combined");
        var menu = RecipeFillFixtures.table(helper, player, 51);
        menu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS, 1));
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 1));
        var backpack = new RecipeFillFixtures.TestSource(new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 1), ItemStack.EMPTY), -1);
        var pouch = new RecipeFillFixtures.TestSource(new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 9)), -1);
        String first = backpack.install(player, CarriedIngredientSources.BACKPACK);
        String second = pouch.install(player, CarriedIngredientSources.POUCH);
        try {
            var before = RecipeFillFixtures.multiset(player, backpack.container, pouch.container);
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "combined fill");
            check(player.getInventory().getItem(9).isEmpty(), "player plank used after the grid's own");
            check(backpack.container.getItem(0).isEmpty(), "backpack before pouch");
            check(pouch.container.getItem(0).getCount() == 8, "pouch gives the last plank only");
            check(RecipeFillFixtures.multiset(player, backpack.container, pouch.container).equals(before), "exact conservation");
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, RecipeFillRequestPayload.MAX) == RecipeFillOutcome.FILLED, "max");
            check(menu.getSlot(1).getItem().getCount() == 3, "four plus eight planks make three batches");
            check(RecipeFillFixtures.multiset(player, backpack.container, pouch.container).equals(before), "still conserved");
        } finally {
            CarriedIngredientSources.unregister(first);
            CarriedIngredientSources.unregister(second);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void externalOnlyAndProtectedCarrier(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "external_only");
        RecipeFillFixtures.table(helper, player, 52);
        // The "carrier" sits in inventory slot 9 and is itself a valid ingredient: it must never be used.
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 64));
        var source = new RecipeFillFixtures.TestSource(new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 3)), 9);
        String id = source.install(player, CarriedIngredientSources.BACKPACK);
        try {
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.MISSING, "carrier slot is not an ingredient");
            check(player.getInventory().getItem(9).getCount() == 64, "carrier untouched");
            source.container.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "external-only fill");
            check(source.container.isEmpty() && player.getInventory().getItem(9).getCount() == 64, "all four from storage");
        } finally {
            CarriedIngredientSources.unregister(id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void leftoversNeverGoIntoStorage(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "leftovers");
        var menu = RecipeFillFixtures.table(helper, player, 53);
        menu.getSlot(9).set(new ItemStack(Items.DIRT, 2));
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        var source = new RecipeFillFixtures.TestSource(new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 4), ItemStack.EMPTY, ItemStack.EMPTY), -1);
        String id = source.install(player, CarriedIngredientSources.BACKPACK);
        try {
            var before = RecipeFillFixtures.multiset(player, source.container);
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.NO_SPACE,
                    "storage has room, but leftovers only go to the inventory");
            check(RecipeFillFixtures.multiset(player, source.container).equals(before) && source.container.getItem(0).getCount() == 4, "nothing moved");
        } finally {
            CarriedIngredientSources.unregister(id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void commitBoundaryAndReentryRefuse(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "boundary");
        var menu = RecipeFillFixtures.table(helper, player, 54);
        var source = new RecipeFillFixtures.TestSource(new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 8)), -1);
        String id = source.install(player, CarriedIngredientSources.BACKPACK);
        try {
            var before = RecipeFillFixtures.multiset(player, source.container);
            source.forceChanged = true;
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.STALE, "a changed source refuses at the boundary");
            check(RecipeFillFixtures.multiset(player, source.container).equals(before) && menu.getSlot(1).getItem().isEmpty(), "nothing written");

            source.forceChanged = false;
            AtomicReference<RecipeFillOutcome> nested = new AtomicReference<>();
            source.onWithdraw = s -> {
                long token = RecipeFillSessions.publish(player, true);
                nested.set(RecipeFillService.execute(player, 54, token, RecipeFillFixtures.CRAFTING_TABLE, 1));
            };
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED, "outer fill completes");
            check(nested.get() == RecipeFillOutcome.STALE, "a fill started inside a write is refused: " + nested.get());
            check(menu.getSlot(1).getItem().getCount() == 1, "exactly one batch");
            check(RecipeFillFixtures.multiset(player, source.container).equals(before), "conserved across the nested attempt");
        } finally {
            CarriedIngredientSources.unregister(id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aliasedBackingCountsOnce(GameTestHelper helper) {
        ServerPlayer player = RecipeFillFixtures.player(helper, "alias");
        var menu = RecipeFillFixtures.table(helper, player, 55);
        var shared = new SimpleContainer(new ItemStack(Items.OAK_PLANKS, 4));
        var first = new RecipeFillFixtures.TestSource(shared, -1);
        var second = new RecipeFillFixtures.TestSource(shared, -1);
        String a = first.install(player, CarriedIngredientSources.BACKPACK);
        String b = second.install(player, CarriedIngredientSources.POUCH);
        try {
            check(RecipeFillFixtures.fill(player, RecipeFillFixtures.CRAFTING_TABLE, RecipeFillRequestPayload.MAX) == RecipeFillOutcome.FILLED, "fill");
            check(menu.getSlot(1).getItem().getCount() == 1 && shared.isEmpty(), "four planks are one batch, not two");
        } finally {
            CarriedIngredientSources.unregister(a);
            CarriedIngredientSources.unregister(b);
        }
        helper.succeed();
    }
}
