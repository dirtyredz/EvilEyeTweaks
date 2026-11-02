package io.github.dirtyredz.evileyetweaks.inventory.furnace.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.dirtyredz.evileyetweaks.inventory.furnace.FurnaceRoutingHooks;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Wraps only the existing {@code canSmelt} call inside {@code quickMoveStack}. The menu keeps its own
 * transfer algorithm; this answers "prefer smelting?" with "no" for forced fuels that fit the fuel slot.
 * Covers furnace, smoker, blast furnace and modded menus that inherit this method.
 */
@Mixin(AbstractFurnaceMenu.class)
abstract class AbstractFurnaceMenuMixin {
    @Shadow
    protected abstract boolean isFuel(ItemStack stack);

    @Shadow @org.spongepowered.asm.mixin.Final
    protected net.minecraft.world.level.Level level;

    @WrapOperation(method = "quickMoveStack",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/AbstractFurnaceMenu;canSmelt(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean evileye_tweaks$preferForcedFuel(AbstractFurnaceMenu menu, ItemStack stack, Operation<Boolean> original) {
        ItemStack fuelSlot = menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT).getItem();
        return FurnaceRoutingHooks.canSmelt(level, stack, this.isFuel(stack), fuelSlot, () -> original.call(menu, stack));
    }
}
