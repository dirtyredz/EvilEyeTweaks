package io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Which backpack the player "carries": the first one {@code PlayerInventoryProvider.runOnBackpacks} meets (inventory and
 * Curios back slot alike), the one Sophisticated's own open key would open. Read-only: it never builds a wrapper or
 * touches storage. Shared by the embedded tab's opening and the recipe fill's carried source.
 */
public final class BackpackDiscovery {
    /** Where the selected backpack lives, and the live stack there. */
    public record Found(ItemStack stack, String handlerName, String identifier, int slot) {
        public BackpackContext.Item context() {
            return new BackpackContext.Item(handlerName, identifier, slot);
        }

        /** The player inventory index (0..35) when the backpack sits in the main inventory, else -1 (worn, offhand). */
        public int inventorySlot() {
            return PlayerInventoryProvider.MAIN_INVENTORY.equals(handlerName) ? slot : -1;
        }

        /** True when {@code other} names the same place and the very same stack object. */
        public boolean same(Found other) {
            return other != null && other.stack() == stack && other.slot() == slot && other.handlerName().equals(handlerName)
                    && other.identifier().equals(identifier);
        }
    }

    private BackpackDiscovery() {
    }

    /** The selected backpack, or null when the player carries none. */
    public static Found first(Player player) {
        AtomicReference<Found> found = new AtomicReference<>();
        PlayerInventoryProvider.get().runOnBackpacks(player, (stack, handlerName, identifier, slot) -> {
            found.set(new Found(stack, handlerName, identifier, slot));
            return true;
        });
        return found.get();
    }
}
