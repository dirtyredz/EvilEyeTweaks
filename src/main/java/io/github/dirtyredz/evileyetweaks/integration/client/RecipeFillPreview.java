package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillAssembly;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.RecipeFillService;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillFacts;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.CraftingRecipeLayout;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The client's read-only run of the server's planner: the open menu's own slots (as the client sees them) plus the
 * carried availability the server published, planned for as many batches as fit. Nothing is written and no storage is
 * touched. Results are cached per menu state, availability revision and recipe, since recipe viewers ask every frame.
 */
final class RecipeFillPreview {
    /** The recipe or menu is not one a fill supports; the viewer keeps its own handling. */
    static final int UNSUPPORTED = -1;

    private static AbstractContainerMenu cachedMenu;
    private static int cachedState = -1;
    private static int cachedRevision = -1;
    private static final Map<String, Integer> CACHE = new HashMap<>();

    private RecipeFillPreview() {
    }

    static void clear() {
        cachedMenu = null;
        CACHE.clear();
    }

    /** Batches a MAX fill would place (0 when none), or {@link #UNSUPPORTED}. */
    static int batches(Player player, AbstractContainerMenu menu, String recipeId, List<ItemStack> available, int revision) {
        if (menu != cachedMenu || menu.getStateId() != cachedState || revision != cachedRevision) {
            CACHE.clear();
            cachedMenu = menu;
            cachedState = menu.getStateId();
            cachedRevision = revision;
        }
        return CACHE.computeIfAbsent(recipeId, id -> compute(player, menu, id, available));
    }

    private static int compute(Player player, AbstractContainerMenu menu, String recipeId, List<ItemStack> available) {
        ResourceLocation id = ResourceLocation.tryParse(recipeId);
        CraftingMenuAccess access = id == null ? null : CraftingMenuAccess.of(player, menu);
        CraftingRecipe recipe = access == null ? null : RecipeFillService.recipe(player.level().getRecipeManager(), id);
        CraftingRecipeLayout layout = recipe == null ? null : CraftingRecipeLayout.of(recipe, access.width(), access.height());
        if (layout == null) return UNSUPPORTED;
        try {
            RecipeFillAssembly.Prepared prepared = RecipeFillAssembly.prepare(player, access, layout,
                    List.of(new RecipeFillAssembly.External(available, index -> true)), Set.of(), RecipeFillFacts.MAX);
            RecipeFillPlan<?> plan = prepared.plan();
            return plan.filled() && CraftingRecipeLayout.matches(recipe, access.width(), access.height(),
                    prepared.gridAfter(), player.level()) ? (int) Math.min(Integer.MAX_VALUE, plan.batches()) : 0;
        } catch (RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(RecipeFillPreview.class).warn("Recipe fill preview of {} failed", recipeId, ex);
            return 0;
        }
    }
}
