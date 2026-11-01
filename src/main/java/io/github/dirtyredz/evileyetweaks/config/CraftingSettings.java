package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Crafting-grid actions requested by Evil Eye Client's crafting keys (Crafting Tweaks replacement): rotate,
 * balance, spread, clear, refill, compress/decompress and right-click stack crafting. The server performs
 * every move; clients only ask.
 *
 * @param enabled                      accept crafting actions at all
 * @param compressRequiresCraftingGrid compress/decompress only while a menu with a crafting grid is open
 * @param compressDenylist             item ids (namespace:path) the compress keys never craft
 */
public record CraftingSettings(boolean enabled, boolean compressRequiresCraftingGrid, Set<String> compressDenylist) {
    public static final CraftingSettings DEFAULT = new CraftingSettings(true, true,
            Set.of("minecraft:sandstone", "minecraft:iron_trapdoor"));

    public CraftingSettings {
        compressDenylist = Set.copyOf(compressDenylist);
    }

    /** The {@code [crafting]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue enabled;
        private final ModConfigSpec.BooleanValue requiresGrid;
        private final ModConfigSpec.ConfigValue<List<? extends String>> denylist;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("crafting");
            enabled = builder
                    .comment("Perform the crafting-grid actions Evil Eye Client's crafting keys ask for (rotate, balance,",
                            "spread, clear, refill last recipe, compress and decompress, right-click to craft a stack).")
                    .translation("evileye_tweaks.configuration.craftingActions")
                    .define("craftingActions", DEFAULT.enabled());
            requiresGrid = builder
                    .comment("Compress and decompress only while a screen with a crafting grid is open (crafting table or",
                            "the player inventory). False also allows them in other containers.")
                    .translation("evileye_tweaks.configuration.compressRequiresCraftingGrid")
                    .define("compressRequiresCraftingGrid", DEFAULT.compressRequiresCraftingGrid());
            denylist = builder
                    .comment("Item ids (namespace:path) the compress keys never craft.")
                    .translation("evileye_tweaks.configuration.compressDenylist")
                    .defineListAllowEmpty("compressDenylist", List.of("minecraft:sandstone", "minecraft:iron_trapdoor"),
                            () -> "minecraft:sandstone", value -> value instanceof String s && s.contains(":"));
            builder.pop();
        }

        CraftingSettings read() {
            Set<String> ids = new LinkedHashSet<>();
            for (String id : denylist.get()) {
                ids.add(id.strip());
            }
            return new CraftingSettings(enabled.get(), requiresGrid.get(), ids);
        }
    }
}
