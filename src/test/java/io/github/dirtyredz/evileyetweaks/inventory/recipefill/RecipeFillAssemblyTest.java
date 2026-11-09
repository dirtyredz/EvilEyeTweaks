package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.CraftingRecipeLayout;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillFacts;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan;
import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RecipeFillAssemblyTest {
    @BeforeAll
    static void bootstrap() {
        // NeoForge feature-flag init needs a (possibly empty) mod list outside a launched game.
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void shapedMissingMiddleIsNotConfusedWithAnIntentionalBlank() {
        var shaft = Ingredient.of(Items.STICK);
        var plank = Ingredient.of(Items.OAK_PLANKS);
        var missingMiddle = new CraftingRecipeLayout(2, 2, java.util.Arrays.asList(shaft, plank, shaft, null));
        var blankMiddle = new CraftingRecipeLayout(2, 2, java.util.Arrays.asList(shaft, null, shaft, null));
        var external = new RecipeFillAssembly.External(List.of(new ItemStack(Items.STICK, 4)), i -> true);
        assertEquals(RecipeFillPlan.Outcome.MISSING, prepare(missingMiddle, external).plan().outcome());
        var complete = prepare(blankMiddle, external);
        assertEquals(2, complete.plan().batches());
        assertTrue(complete.gridAfter().get(1).isEmpty());
        assertTrue(complete.gridAfter().get(3).isEmpty());
    }

    @Test
    void overlappingAlternativesAndNonwithdrawableCandidatesKeepPlannerSemantics() {
        var alternatives = Ingredient.of(Items.OAK_PLANKS, Items.BIRCH_PLANKS);
        var layout = new CraftingRecipeLayout(2, 2,
                java.util.Arrays.asList(alternatives, Ingredient.of(Items.OAK_PLANKS), null, null));
        var contents = List.of(new ItemStack(Items.OAK_PLANKS, 2), new ItemStack(Items.BIRCH_PLANKS, 2));
        assertEquals(2, prepare(layout, new RecipeFillAssembly.External(contents, i -> true)).plan().batches());
        var refused = prepare(layout, new RecipeFillAssembly.External(contents, i -> false));
        assertEquals(RecipeFillPlan.Outcome.MISSING, refused.plan().outcome());
        assertNull(refused.plan().grid(), "refusals carry no writes");
        assertEquals(2, contents.getFirst().getCount());
    }

    private static RecipeFillAssembly.Prepared prepare(CraftingRecipeLayout layout, RecipeFillAssembly.External external) {
        var grid = new SimpleContainer(4);
        var access = new CraftingMenuAccess(null, null, 2, 2,
                IntStream.range(0, 4).mapToObj(i -> new Slot(grid, i, 0, 0)).toList(), null, List.of());
        return RecipeFillAssembly.prepare(null, access, layout, List.of(external), Set.of(), RecipeFillFacts.MAX);
    }

    @Test
    void cogwheelRequiresBothShaftAndPlankForSingleAndMax() {
        // Create's cogwheel is shapeless shaft + planks. A stick stands in for the uninstalled shaft item.
        var recipe = new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(Items.COMPASS),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.STICK), Ingredient.of(Items.OAK_PLANKS)));
        var layout = CraftingRecipeLayout.of(recipe, 2, 2);
        for (long amount : new long[]{1, RecipeFillFacts.MAX}) {
            for (int supplies = 0; supplies < 4; supplies++) {
                var grid = new SimpleContainer(4);
                var access = new CraftingMenuAccess(null, null, 2, 2,
                        IntStream.range(0, 4).mapToObj(i -> new Slot(grid, i, 0, 0)).toList(), null, List.of());
                var external = new RecipeFillAssembly.External(List.of(
                        (supplies & 1) != 0 ? new ItemStack(Items.STICK, 2) : ItemStack.EMPTY,
                        (supplies & 2) != 0 ? new ItemStack(Items.OAK_PLANKS, 2) : ItemStack.EMPTY), i -> true);
                var prepared = RecipeFillAssembly.prepare(null, access, layout, List.of(external), Set.of(), amount);
                assertEquals(supplies == 3 ? RecipeFillPlan.Outcome.FILLED : RecipeFillPlan.Outcome.MISSING,
                        prepared.plan().outcome(), "supplies=" + supplies + ", amount=" + amount);
                assertEquals(supplies == 3 ? (amount == 1 ? 1 : 2) : 0, prepared.plan().batches());
                if (prepared.plan().filled()) {
                    assertTrue(CraftingRecipeLayout.matches(recipe, 2, 2, prepared.gridAfter(), null));
                }
                assertTrue(grid.isEmpty(), "assembly never writes the grid");
            }
        }
    }
}
