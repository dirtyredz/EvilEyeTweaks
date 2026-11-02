package io.github.dirtyredz.evileyetweaks.inventory.actions;

import java.util.List;

/** Exact menu ids or namespace:* exclusions; an exclusion can never grant storage capabilities. */
public final class MenuDenyPolicy {
    public static final List<String> DEFAULT = List.of("ae2:*", "create:*", "minecraft:crafting",
            "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker", "minecraft:anvil",
            "minecraft:merchant", "minecraft:smithing", "minecraft:grindstone", "minecraft:brewing_stand",
            "minecraft:stonecutter", "minecraft:loom", "minecraft:cartography_table", "minecraft:enchantment");

    private MenuDenyPolicy() { }

    public static boolean denied(String type, List<String> patterns) {
        return patterns.stream().anyMatch(pattern -> pattern.equals(type)
                || pattern.endsWith(":*") && type.startsWith(pattern.substring(0, pattern.length() - 1)));
    }
}
