package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * The 2x2 grid: its containers, the server-side result calculation (the player inventory menu's rules, including
 * recipe unlocking through {@link ResultContainer#setRecipeUsed}) and returning the inputs when the menu closes.
 */
final class EquipmentCrafting {
    final CraftingContainer grid;
    final ResultContainer result = new ResultContainer();

    EquipmentCrafting(AbstractContainerMenu menu) {
        this.grid = new TransientCraftingContainer(menu, 2, 2);
    }

    /** Recomputes the result on the server and sends it, as {@code CraftingMenu.slotChangedCraftingGrid} does. */
    void update(AbstractContainerMenu menu, Player player) {
        Level level = player.level();
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        CraftingInput input = grid.asCraftInput();
        ItemStack stack = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, level, (RecipeHolder<CraftingRecipe>) null);
        if (recipe.isPresent() && result.setRecipeUsed(level, serverPlayer, recipe.get())) {
            ItemStack assembled = recipe.get().value().assemble(input, level.registryAccess());
            if (assembled.isItemEnabled(level.enabledFeatures())) {
                stack = assembled;
            }
        }
        result.setItem(0, stack);
        menu.setRemoteSlot(EquipmentSlotLayout.RESULT, stack);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(),
                EquipmentSlotLayout.RESULT, stack));
    }
}
