package io.github.dirtyredz.evileyetweaks.inventory.actions;

import io.github.dirtyredz.evileyetweaks.inventory.actions.mixin.CompoundContainerAccess;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.DropperBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Conservative physical storage classification. Unknown slot and backing-container subclasses fail closed; menus use physical topology. */
public record PlainStorageMenu(List<Slot> storage, List<Slot> main) implements StorageAccess {
    private static final Set<Class<?>> BACKINGS = Set.of(SimpleContainer.class, CompoundContainer.class,
            PlayerEnderChestContainer.class, ChestBlockEntity.class, BarrelBlockEntity.class,
            HopperBlockEntity.class, DispenserBlockEntity.class, DropperBlockEntity.class, ShulkerBoxBlockEntity.class);

    public PlainStorageMenu { storage = List.copyOf(storage); main = List.copyOf(main); }

    public static PlainStorageMenu classify(ServerPlayer player, List<String> denylist) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == player.inventoryMenu && menu.getClass() == net.minecraft.world.inventory.InventoryMenu.class) {
            var main = new ArrayList<Slot>();
            for (int i = 9; i < 36; i++) {
                Slot slot = menu.getSlot(i);
                if (slot.getClass() != Slot.class || slot.container != player.getInventory()
                        || slot.getContainerSlot() != i || !slot.isActive()) return null;
                main.add(slot);
            }
            return MenuDenyPolicy.denied("minecraft:inventory", denylist) ? null : new PlainStorageMenu(List.of(), main);
        }
        String type;
        try { type = BuiltInRegistries.MENU.getKey(menu.getType()).toString(); }
        catch (UnsupportedOperationException ex) { return null; }
        if (type.startsWith("dankstorage:")) return null; // Specialized commit adapter only.
        if (MenuDenyPolicy.denied(type, denylist)) return null;
        int count = menu.slots.size() - 36;
        if (count < 1 || count > StorageTopology.MAX_STORAGE_INDICES) return null;
        Container backing = menu.getSlot(0).container;
        if (!BACKINGS.contains(backing.getClass()) && !io.github.dirtyredz.evileyetweaks.integration.ironchests.IronChestsBacking.recognized(
                net.neoforged.fml.ModList.get().isLoaded("ironchest"), backing.getClass().getName())) return null;
        var topology = menu.slots.stream().map(slot -> new StorageTopology.Entry(slot.container, slot.getContainerSlot(),
                slot.getClass() == Slot.class || menu.getClass() == ShulkerBoxMenu.class && slot.container == backing
                && slot.getClass() == ShulkerBoxSlot.class, slot.isActive())).toList();
        if (!StorageTopology.accepts(count, backing, backing.getContainerSize(), player.getInventory(), topology)) return null;
        // A compound container can conceal arbitrary mod callbacks; validate both backing halves recursively.
        if (backing instanceof CompoundContainer compound && !plainCompound(compound)) return null;
        var storage = new ArrayList<Slot>();
        var main = new ArrayList<Slot>();
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.getSlot(i);
            if ((slot.getClass() != Slot.class && !(i < count && menu.getClass() == ShulkerBoxMenu.class
                    && slot.getClass() == ShulkerBoxSlot.class)) || !slot.isActive()) return null;
            if (i < count) {
                if (slot.container != backing || slot.getContainerSlot() != i) return null;
                storage.add(slot);
            } else {
                int expected = i < count + 27 ? i - count + 9 : i - count - 27;
                if (slot.container != player.getInventory() || slot.getContainerSlot() != expected) return null;
                if (expected >= 9) main.add(slot);
            }
        }
        return main.size() == 27 ? new PlainStorageMenu(storage, main) : null;
    }

    /**
     * Main-inventory-only access for a menu that carries the player's 27 main slots as plain {@link Slot}s (the
     * equipment panel, the panel's Trash Can): sort works on the inventory, transfer has no storage to move to. Null
     * unless each main inventory slot 9..35 appears exactly once, active and of the plain class.
     */
    public static PlainStorageMenu mainOnly(AbstractContainerMenu menu, ServerPlayer player) {
        Slot[] main = new Slot[27];
        for (Slot slot : menu.slots) {
            if (slot.container != player.getInventory() || slot.getContainerSlot() < 9 || slot.getContainerSlot() >= 36) continue;
            if (slot.getClass() != Slot.class || !slot.isActive() || main[slot.getContainerSlot() - 9] != null) return null;
            main[slot.getContainerSlot() - 9] = slot;
        }
        for (Slot slot : main) if (slot == null) return null;
        return new PlainStorageMenu(List.of(), List.of(main));
    }

    private static boolean plainCompound(CompoundContainer container) {
        CompoundContainerAccess access = (CompoundContainerAccess) container;
        Container first = access.evileye$first();
        Container second = access.evileye$second();
        return first != second && plainHalf(first) && plainHalf(second);
    }
    private static boolean plainHalf(Container container) {
        return container.getClass() == ChestBlockEntity.class || container.getClass() == SimpleContainer.class;
    }
}
