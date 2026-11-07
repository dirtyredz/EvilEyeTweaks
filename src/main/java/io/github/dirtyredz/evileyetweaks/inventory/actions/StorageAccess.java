package io.github.dirtyredz.evileyetweaks.inventory.actions;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/** Only inspected physical stores implement this contract; no generic mod-slot fallback. */
public interface StorageAccess {
    List<Slot> storage();
    List<Slot> main();
    default int capacity(Slot slot, ItemStack stack) {
        return Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack));
    }
    default boolean movable(Slot slot, ServerPlayer player) { return slot.isActive() && slot.mayPickup(player); }
    default boolean unchanged() { return true; }
    default void commit(List<Slot> slots, List<ItemStack> result) {
        for (int i = 0; i < slots.size(); i++) {
            if (!ItemStack.matches(result.get(i), slots.get(i).getItem())) slots.get(i).set(result.get(i));
        }
    }
    /**
     * A store with its own sort rules (Sophisticated Backpacks' no-sort and memorised slots, its sort order): the
     * storage sort runs this instead of the shared planner. Null (the default) uses the planner.
     */
    default Runnable nativeStorageSort() { return null; }
    /** A menu that classifies itself ({@link StorageAccessProvider}) first, then vanilla topology, then Dank. */
    static StorageAccess classify(ServerPlayer player, List<String> denied) {
        if (player.containerMenu instanceof StorageAccessProvider provider) {
            String type;
            try { type = net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(player.containerMenu.getType()).toString(); }
            catch (UnsupportedOperationException ex) { return null; }
            return MenuDenyPolicy.denied(type, denied) ? null : provider.storageAccess(player);
        }
        StorageAccess plain = PlainStorageMenu.classify(player, denied);
        if (plain != null) return plain;
        if (net.neoforged.fml.ModList.get().isLoaded("dankstorage"))
            return io.github.dirtyredz.evileyetweaks.integration.dank.DankInventoryAccess.classify(player, denied);
        return null;
    }
}
