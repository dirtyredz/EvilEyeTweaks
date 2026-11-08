package io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A registered crafting recipe laid onto a grid of a given size: one ingredient (or none) per cell, row-major. Only
 * ordinary shaped and shapeless recipes are laid out; special recipes (dyeing, map cloning, fireworks...) and any other
 * recipe class are unsupported, so the viewer keeps its own handling for them. Shaped patterns sit at the top-left
 * corner; shapeless ingredients fill cells in order. Shared by the client preview and the server fill; the server also
 * checks the final arrangement with the recipe's own {@link #matches}.
 *
 * @param cells one entry per grid cell; null for a cell that must stay empty
 */
public record CraftingRecipeLayout(int width, int height, List<Ingredient> cells) {
    public CraftingRecipeLayout {
        if (width < 1 || height < 1 || cells.size() != width * height) throw new IllegalArgumentException("One cell per grid slot");
        cells = java.util.Collections.unmodifiableList(new ArrayList<>(cells));
    }

    /** The recipe on a {@code width} x {@code height} grid, or null when it is unsupported or does not fit. */
    public static CraftingRecipeLayout of(CraftingRecipe recipe, int width, int height) {
        if (recipe == null || recipe.isSpecial() || width < 1 || height < 1) return null;
        List<Ingredient> cells = new ArrayList<>();
        for (int i = 0; i < width * height; i++) cells.add(null);
        if (recipe instanceof ShapedRecipe shaped) {
            if (shaped.getWidth() > width || shaped.getHeight() > height) return null;
            List<Ingredient> pattern = shaped.getIngredients();
            if (pattern.size() != shaped.getWidth() * shaped.getHeight()) return null;
            for (int y = 0; y < shaped.getHeight(); y++) {
                for (int x = 0; x < shaped.getWidth(); x++) {
                    Ingredient ingredient = pattern.get(y * shaped.getWidth() + x);
                    cells.set(y * width + x, ingredient == null || ingredient.isEmpty() ? null : ingredient);
                }
            }
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            List<Ingredient> ingredients = shapeless.getIngredients();
            if (ingredients.isEmpty() || ingredients.size() > width * height) return null;
            for (int i = 0; i < ingredients.size(); i++) {
                if (ingredients.get(i).isEmpty()) return null;
                cells.set(i, ingredients.get(i));
            }
        } else {
            return null;
        }
        return cells.stream().allMatch(java.util.Objects::isNull) ? null : new CraftingRecipeLayout(width, height, cells);
    }

    /** True when {@code stack} may sit in {@code cell}: an ingredient cell accepts what its ingredient tests. */
    public boolean accepts(int cell, ItemStack stack) {
        Ingredient ingredient = cells.get(cell);
        return ingredient != null && !stack.isEmpty() && ingredient.test(stack);
    }

    public boolean required(int cell) {
        return cells.get(cell) != null;
    }

    /** The recipe's own verdict on a final grid, row-major; the server's last word before writing anything. */
    public static boolean matches(CraftingRecipe recipe, int width, int height, List<ItemStack> grid, Level level) {
        return grid.size() == width * height && recipe.matches(CraftingInput.of(width, height, grid), level);
    }
}
