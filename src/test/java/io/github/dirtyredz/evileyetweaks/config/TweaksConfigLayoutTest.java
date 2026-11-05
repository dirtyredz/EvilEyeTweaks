package io.github.dirtyredz.evileyetweaks.config;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Pins the toml shape: existing config files must keep their section order, keys and defaults. */
class TweaksConfigLayoutTest {
    @Test void topLevelSectionsKeepFileOrder(){
        var sections=new ArrayList<>(TweaksConfig.SPEC.getValues().valueMap().keySet());
        assertEquals(List.of("sorting","transfer","refill","furnace","doors","pickup","food"),sections.subList(0,7));
    }
    @Test void inventoryAndFeatureKeysKeepTheirPathsAndDefaults(){
        Map<String,Object> defaults=new HashMap<>();
        collect(TweaksConfig.SPEC.getValues(),defaults);
        assertEquals(true,defaults.get("sorting.enabled"));
        assertEquals(true,defaults.get("transfer.enabled"));
        assertEquals(io.github.dirtyredz.evileyetweaks.inventory.actions.MenuDenyPolicy.DEFAULT,defaults.get("transfer.deniedMenus"));
        assertEquals(true,defaults.get("refill.enabled"));
        assertEquals(true,defaults.get("furnace.forceFuelRouting"));
        assertEquals(true,defaults.get("doors.enableDoors"));
        assertEquals(false,defaults.get("doors.enableFenceGates"));
        assertEquals(10,defaults.get("doors.recursiveOpeningMaxBlocksDistance"));
        assertEquals(List.of(),defaults.get("doors.doorBlockBlacklist"));
        assertEquals(true,defaults.get("pickup.backpackReceipts"));
        assertEquals(true,defaults.get("food.syncFoodSnapshots"));
    }
    @Test void unloadedSpecYieldsDefaultSnapshots(){
        TweaksConfig.reload();
        assertEquals(InventoryActionSettings.DEFAULT,TweaksConfig.inventoryActions());
        assertEquals(DoorSettings.DEFAULT,TweaksConfig.doors());
    }
    private static void collect(com.electronwill.nightconfig.core.UnmodifiableConfig node,Map<String,Object> out){
        for(Object value:node.valueMap().values()){
            if(value instanceof ModConfigSpec.ConfigValue<?> leaf)out.put(String.join(".",leaf.getPath()),leaf.getDefault());
            else if(value instanceof com.electronwill.nightconfig.core.UnmodifiableConfig child)collect(child,out);
        }
    }
}
