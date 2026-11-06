package io.github.dirtyredz.evileyetweaks.integration.curios;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.HandlerShape;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.inventory.CurioSlot;
import top.theillusivec4.curios.common.network.server.sync.SPacketSyncRender;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Real Curios slots over the player's existing handlers. Storage, validation ({@code isItemValid}, equip and
 * unequip events, binding) and slot extensions stay upstream: each slot is Curios's own {@link CurioSlot}, built with
 * the same full constructor the stock menu uses, functional over {@code getStacks()} and cosmetic over
 * {@code getCosmeticStacks()}. Only visible types are shown; types without cosmetics get no cosmetic slot.
 */
final class CuriosEquipmentSlots {
    /** What a topology change looks like: any of these differing closes the menu. */
    record Shape(String identifier, int handlerIdentity, int stacksIdentity, int cosmeticIdentity, int slots,
                 boolean hasCosmetic, boolean visible) {
    }

    private CuriosEquipmentSlots() {
    }

    private static Optional<ICuriosItemHandler> inventory(Player player) {
        return CuriosApi.getCuriosInventory(player);
    }

    static List<CurioSlotId> topology(Player player) {
        List<HandlerShape> shapes = new ArrayList<>();
        inventory(player).ifPresent(inventory -> {
            for (Map.Entry<String, ICurioStacksHandler> entry : inventory.getCurios().entrySet()) {
                ICurioStacksHandler handler = entry.getValue();
                if (handler.isVisible() && handler.getSlots() > 0) {
                    shapes.add(new HandlerShape(entry.getKey(), handler.getSlots(), handler.hasCosmetic()));
                }
            }
        });
        return EquipmentSlotLayout.curioSlots(shapes);
    }

    static List<Shape> fingerprint(Player player) {
        List<Shape> out = new ArrayList<>();
        inventory(player).ifPresent(inventory -> {
            for (Map.Entry<String, ICurioStacksHandler> entry : inventory.getCurios().entrySet()) {
                ICurioStacksHandler handler = entry.getValue();
                out.add(new Shape(entry.getKey(), System.identityHashCode(handler), System.identityHashCode(handler.getStacks()),
                        System.identityHashCode(handler.getCosmeticStacks()), handler.getSlots(), handler.hasCosmetic(),
                        handler.isVisible()));
            }
        });
        return out;
    }

    /** The slot for one identity; an inert placeholder when the handler no longer has it (client display only). */
    static Slot create(Player player, CurioSlotId id) {
        Optional<ICurioStacksHandler> found = inventory(player).flatMap(inventory -> inventory.getStacksHandler(id.identifier()));
        if (found.isPresent()) {
            ICurioStacksHandler handler = found.get();
            if (id.index() < handler.getSlots() && (!id.cosmetic() || handler.hasCosmetic())) {
                return new CurioSlot(player, id.cosmetic() ? handler.getCosmeticStacks() : handler.getStacks(), id.index(),
                        id.identifier(), 0, 0, handler.getRenders(), handler.getActiveStates(), handler.canToggleRendering(),
                        id.cosmetic(), id.cosmetic());
            }
        }
        return new Slot(new SimpleContainer(1), 0, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player p) {
                return false;
            }
        };
    }

    static void describe(Slot slot, CompoundTag entry) {
        String identifier = entry.getString("Id");
        entry.putString("Name", "curios.identifier." + identifier);
        entry.putString("Icon", CuriosApi.getSlotIcon(identifier).toString());
        if (slot instanceof CurioSlot curio) {
            entry.putBoolean("Toggle", curio.canToggleRender());
            entry.putBoolean("Render", curio.getRenderStatus());
            entry.putBoolean("Active", curio.isActiveState());
        } else {
            entry.putBoolean("Placeholder", true);
        }
    }

    /** Sets a functional slot's render flag where Curios allows toggling, then syncs it through Curios's own payload. */
    static void setRender(Player player, String identifier, int index, boolean render) {
        inventory(player).flatMap(inventory -> inventory.getStacksHandler(identifier)).ifPresent(handler -> {
            NonNullList<Boolean> renders = handler.getRenders();
            if (!handler.canToggleRendering() || index < 0 || index >= renders.size() || renders.get(index) == render) {
                return;
            }
            renders.set(index, render);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SPacketSyncRender(player.getId(), identifier, index, render));
        });
    }

    /** The creative middle-click stack for a curio slot, honouring its extension; empty when not a curio slot. */
    static ItemStack cloneStack(Slot slot) {
        if (slot instanceof CurioSlot curio) {
            return curio.getSlotExtension().getCloneStack(curio.getSlotContext(), curio.getItem());
        }
        return ItemStack.EMPTY;
    }

    static boolean isCurioSlot(Slot slot) {
        return slot instanceof CurioSlot;
    }
}
