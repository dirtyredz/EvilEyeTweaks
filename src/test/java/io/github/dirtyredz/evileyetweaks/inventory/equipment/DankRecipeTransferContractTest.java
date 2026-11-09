package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DankRecipeTransfer recognises our equipment menus by these exact class names (see docs/GOTCHAS.md). Curios is not on
 * the test classpath, so the source files are checked rather than loading the classes.
 */
class DankRecipeTransferContractTest {
    private static final List<String> MENU_NAMES = List.of(
            "io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu",
            "io.github.dirtyredz.evileyetweaks.integration.curios.CuriosEquipmentMenu");

    @Test
    void equipmentMenusKeepTheNamesDankRecipeTransferMatches() throws Exception {
        for (String name : MENU_NAMES) {
            Path source = Path.of("src/main/java", name.replace('.', '/') + ".java");
            assertTrue(Files.exists(source), "menu moved or renamed: " + source);
            String simple = name.substring(name.lastIndexOf('.') + 1);
            assertTrue(Files.readString(source).contains("class " + simple), simple + " no longer declared in " + source);
        }
    }
}
