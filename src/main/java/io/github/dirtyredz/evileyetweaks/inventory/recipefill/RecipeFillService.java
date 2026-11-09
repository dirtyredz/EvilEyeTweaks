package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillFacts;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.CraftingRecipeLayout;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillCommit;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The server side of a recipe fill: claim the token, resolve the recipe on the server, bind the carried storage, plan
 * the whole fill, check the final grid with the recipe itself, then write it all or nothing. Runs on the server thread.
 * The request supplies only a recipe id and an amount; items, slots, variants and results are never taken from it.
 */
public final class RecipeFillService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeFillService.class);

    private RecipeFillService() {
    }

    public static RecipeFillOutcome execute(ServerPlayer player, int container, long token, ResourceLocation recipeId, int amount) {
        RecipeFillOutcome outcome = attempt(player, container, token, recipeId, amount);
        LOGGER.info("Recipe fill request {} x{} on container {}: {}", recipeId, amount, container, outcome.id());
        return outcome;
    }

    private static RecipeFillOutcome attempt(ServerPlayer player, int container, long token, ResourceLocation recipeId, int amount) {
        if (!RecipeFillSessions.claim(player, container, token)) return RecipeFillOutcome.STALE;
        if (!player.isAlive() || player.isSpectator() || !player.containerMenu.stillValid(player)
                || !player.containerMenu.getCarried().isEmpty()) return RecipeFillOutcome.STALE;
        if (amount < 1) {
            LOGGER.info("Recipe fill {} refused: invalid_amount={} menu={}", recipeId, amount, player.containerMenu.getClass().getName());
            return RecipeFillOutcome.UNSUPPORTED;
        }
        CraftingMenuAccess access = CraftingMenuAccess.of(player);
        CraftingRecipe recipe = recipe(player.server.getRecipeManager(), recipeId);
        CraftingRecipeLayout layout = access == null || recipe == null ? null : CraftingRecipeLayout.of(recipe, access.width(), access.height());
        if (layout == null) {
            LOGGER.info("Recipe fill {} refused: unsupported_menu_recipe_layout menu={} grid={}x{}", recipeId,
                    player.containerMenu.getClass().getName(), access == null ? 0 : access.width(), access == null ? 0 : access.height());
            return RecipeFillOutcome.UNSUPPORTED;
        }

        List<CarriedIngredientSource> sources = CarriedIngredientSources.bind(player);
        List<RecipeFillAssembly.External> external = new ArrayList<>();
        Set<Integer> locked = new HashSet<>();
        for (CarriedIngredientSource source : sources) {
            external.add(new RecipeFillAssembly.External(source.contents(), source::withdrawable));
            if (source.carrierInventorySlot() >= 0) locked.add(source.carrierInventorySlot());
        }
        long add = amount == RecipeFillRequestPayload.MAX ? RecipeFillFacts.MAX : amount;
        RecipeFillAssembly.Prepared prepared;
        try {
            prepared = RecipeFillAssembly.prepare(player, access, layout, external, locked, add);
        } catch (IllegalStateException | ArithmeticException ex) {
            LOGGER.error("Recipe fill {} refused: invariant_failure menu={} grid={}x{}", recipeId,
                    player.containerMenu.getClass().getName(), access.width(), access.height(), ex);
            return RecipeFillOutcome.UNSUPPORTED;
        }
        if (!prepared.plan().filled()) return RecipeFillOutcome.of(prepared.plan().outcome());
        if (!CraftingRecipeLayout.matches(recipe, access.width(), access.height(), prepared.gridAfter(), player.level())) {
            LOGGER.warn("Recipe fill {} refused: final_grid_mismatch menu={} grid={}x{} ingredients={}", recipeId,
                    player.containerMenu.getClass().getName(), access.width(), access.height(),
                    prepared.gridAfter().stream().limit(9).map(stack -> stack.isEmpty() ? "empty"
                            : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()) + " x" + stack.getCount()).toList());
            return RecipeFillOutcome.UNSUPPORTED;
        }
        return RecipeFillCommit.commit(player, prepared, sources) ? RecipeFillOutcome.FILLED : RecipeFillOutcome.STALE;
    }

    /** The registered crafting recipe {@code id} names, or null; shared with the client preview. */
    public static CraftingRecipe recipe(RecipeManager recipes, ResourceLocation id) {
        Optional<RecipeHolder<?>> holder = recipes.byKey(id);
        if (holder.isEmpty()) return null;
        Recipe<?> value = holder.get().value();
        return value.getType() == RecipeType.CRAFTING && value instanceof CraftingRecipe crafting ? crafting : null;
    }
}
