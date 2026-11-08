package io.github.dirtyredz.evileyetweaks.integration;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingTableMenus;
import net.neoforged.fml.ModList;

/**
 * Loader gate for Ars Nouveau: when it is loaded, its craft glyph / portable crafting menu (a {@code CraftingMenu}
 * whose {@code stillValid} does not need a table block) counts as a plain crafting table for the recipe fill. Names
 * the menu class as a string, so there is no compile-time dependency on Ars Nouveau.
 */
public final class ArsNouveauIntegration {
    public static final String ARS_NOUVEAU = "ars_nouveau";
    public static final String CRAFT_MENU = "com.hollingsworth.arsnouveau.common.spell.effect.EffectCraft$CustomWorkbench";

    private ArsNouveauIntegration() {
    }

    /** Registers Ars Nouveau's craft menu as a crafting table when the mod is loaded. */
    public static void register() {
        if (ModList.get().isLoaded(ARS_NOUVEAU)) {
            CraftingTableMenus.allow(CRAFT_MENU);
        }
    }
}
