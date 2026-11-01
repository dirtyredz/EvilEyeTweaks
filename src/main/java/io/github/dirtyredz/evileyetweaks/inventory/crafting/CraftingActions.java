package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.config.CraftingSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Server entry for crafting actions: checks the request against the player's open menu and settings, then
 * hands it to the operation that owns it. Every move happens here, on the server thread.
 */
public final class CraftingActions {
    private CraftingActions() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.ItemCraftedEvent.class, LastCraft::onItemCrafted);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, LastCraft::onLoggedOut);
    }

    /** Performs {@code action}; returns false for rejected requests. */
    public static boolean perform(ServerPlayer player, int containerId, CraftingAction action, int slotIndex) {
        CraftingSettings settings = TweaksConfig.crafting();
        AbstractContainerMenu menu = player.containerMenu;
        if (!settings.enabled() || menu.containerId != containerId || !menu.stillValid(player) || player.isSpectator()) {
            return false;
        }
        CraftingGrid grid = CraftingGrid.of(menu);
        if (action.usesHoveredItem()) {
            return compress(player, menu, grid, action, slotIndex, settings);
        }
        if (grid == null) {
            return false;
        }
        switch (action) {
            case ROTATE -> GridOperations.rotate(grid, true);
            case ROTATE_COUNTER_CLOCKWISE -> GridOperations.rotate(grid, false);
            case BALANCE -> GridOperations.balance(grid);
            case SPREAD -> GridOperations.spread(grid);
            case CLEAR -> GridOperations.clear(grid, player, false);
            case FORCE_CLEAR -> GridOperations.clear(grid, player, true);
            case REFILL_LAST -> LastCraft.refill(player, grid, false);
            case REFILL_LAST_STACK -> LastCraft.refill(player, grid, true);
            case CRAFT_STACK -> {
                if (slotIndex != grid.resultSlot() || grid.resultSlot() < 0) {
                    return false;
                }
                ResultCrafting.craftStack(player, grid);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean compress(ServerPlayer player, AbstractContainerMenu menu, CraftingGrid grid,
                                    CraftingAction action, int slotIndex, CraftingSettings settings) {
        if (settings.compressRequiresCraftingGrid() && grid == null) {
            return false;
        }
        if (slotIndex < 0 || slotIndex >= menu.slots.size() || !menu.getCarried().isEmpty()) {
            return false;
        }
        Slot slot = menu.getSlot(slotIndex);
        ItemStack item = slot.getItem();
        if (item.isEmpty() || !CraftingGrid.isPlayerSlot(slot, player) || !slot.mayPickup(player)) {
            return false;
        }
        Compression.Plan plan = action.decompresses()
                ? Compression.decompressPlan(player.level(), item)
                : Compression.compressPlan(player.level(), item, settings.compressDenylist());
        if (plan == null) {
            return false;
        }
        Compression.craft(player, slot, plan, action.compression());
        return true;
    }
}
