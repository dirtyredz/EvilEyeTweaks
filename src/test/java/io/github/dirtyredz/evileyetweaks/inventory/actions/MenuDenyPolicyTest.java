package io.github.dirtyredz.evileyetweaks.inventory.actions;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MenuDenyPolicyTest {
    @Test void defaultsExcludeVirtualAndProcessMenus() {
        for (String menu : List.of("ae2:terminal", "create:stock_keeper", "minecraft:crafting", "minecraft:furnace", "minecraft:anvil", "minecraft:merchant")) {
            assertTrue(MenuDenyPolicy.denied(menu, MenuDenyPolicy.DEFAULT), menu);
        }
        assertFalse(MenuDenyPolicy.denied("minecraft:generic_9x3", MenuDenyPolicy.DEFAULT));
    }
    @Test void exclusionsHaveExactNamespaceBoundaries() {
        assertTrue(MenuDenyPolicy.denied("mod:chest", List.of("mod:*")));
        assertFalse(MenuDenyPolicy.denied("modded:chest", List.of("mod:*")));
        assertFalse(MenuDenyPolicy.denied("mod:chest_large", List.of("mod:chest")));
        assertTrue(MenuDenyPolicy.denied("minecraft:generic_9x3", List.of("minecraft:generic_9x3")));
    }
}
