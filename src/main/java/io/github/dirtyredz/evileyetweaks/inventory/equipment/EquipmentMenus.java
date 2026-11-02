package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.curios.CuriosEquipmentIntegration;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorInventory;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentSlotLayout.CurioSlotId;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Registers the {@code evileye_tweaks:equipment} menu type and opens it. Opening is validated on the server: the
 * player must be alive and not a spectator, and the curio topology must fit the menu; an item already on the
 * inventory cursor moves to the new menu's cursor (no stack ever comes from the client).
 */
public final class EquipmentMenus {
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EvilEyeTweaks.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<EquipmentMenu>> TYPE =
            MENUS.register("equipment", () -> IMenuTypeExtension.create(EquipmentMenus::fromNetwork));

    private EquipmentMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    /** Client side: the menu described by the opening data, over a display copy of the cosmetic armour. */
    private static EquipmentMenu fromNetwork(int containerId, Inventory inventory, net.minecraft.network.RegistryFriendlyByteBuf buf) {
        EquipmentMenuData data = EquipmentMenuData.read(buf);
        return create(containerId, inventory, data, new SimpleContainer(4), true);
    }

    static EquipmentMenu create(int containerId, Inventory inventory, EquipmentMenuData data, Container cosmetic, boolean writable) {
        if (CuriosEquipmentIntegration.loaded()) {
            return CuriosEquipmentIntegration.createMenu(containerId, inventory, data, cosmetic, writable);
        }
        return new EquipmentMenu(containerId, inventory, data, cosmetic, writable);
    }

    /** Opens the menu for {@code player}; false when the request is refused. */
    public static boolean open(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        List<CurioSlotId> curios = CuriosEquipmentIntegration.loaded() ? CuriosEquipmentIntegration.topology(player) : List.of();
        if (curios.size() > EquipmentSlotLayout.MAX_CURIO_SLOTS) {
            LOGGER.warn("Equipment menu refused for {}: {} curio slots exceed the supported {}",
                    player.getGameProfile().getName(), curios.size(), EquipmentSlotLayout.MAX_CURIO_SLOTS);
            player.displayClientMessage(Component.translatable("evileye_tweaks.equipment.too_many"), false);
            return false;
        }
        EquipmentMenuData data = new EquipmentMenuData(EquipmentMenuData.PROTOCOL, player.getRandom().nextInt(), curios);
        CosmeticArmorInventory cosmetic = CosmeticArmorInventory.of(player);
        ItemStack carried = player.containerMenu == player.inventoryMenu ? player.inventoryMenu.getCarried() : ItemStack.EMPTY;
        if (!carried.isEmpty()) {
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> create(id, inventory, data, cosmetic, cosmetic.readable()),
                Component.translatable("evileye_tweaks.equipment.title")), data::write);
        if (!carried.isEmpty()) {
            if (player.containerMenu instanceof EquipmentMenu) {
                player.containerMenu.setCarried(carried);
            } else {
                player.getInventory().placeItemBackInInventory(carried);
            }
        }
        return player.containerMenu instanceof EquipmentMenu;
    }

    /** The presentation description of {@code menu}, or {@code null} when it is not an equipment menu. */
    public static CompoundTag describe(AbstractContainerMenu menu) {
        return menu instanceof EquipmentMenu equipment ? equipment.describe() : null;
    }
}
