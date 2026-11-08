package io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which {@link CraftingMenu} classes count as a plain crafting table for a recipe fill. The vanilla class always does;
 * a subclass only when named here, because a subclass may change the grid or the rules and then keeps the recipe
 * viewer's own handling. Matching is by exact class name, so there is no compile-time dependency on the mod that owns
 * the subclass; integration adapters name theirs. Such a menu is trusted through its own {@code stillValid}: the fill still requires it to hold.
 */
public final class CraftingTableMenus {
    private static final Set<String> SUBCLASSES = ConcurrentHashMap.newKeySet();

    private CraftingTableMenus() {
    }

    /** Names another {@link CraftingMenu} subclass as a plain crafting table (integration adapters and GameTests). */
    public static void allow(String className) {
        SUBCLASSES.add(className);
    }

    public static boolean isTable(AbstractContainerMenu menu) {
        return menu instanceof CraftingMenu && (menu.getClass() == CraftingMenu.class || SUBCLASSES.contains(menu.getClass().getName()));
    }
}
