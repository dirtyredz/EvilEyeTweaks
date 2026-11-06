package io.github.dirtyredz.evileyetweaks.integration.storage.enderchests;

import com.google.common.base.Strings;
import com.mojang.datafixers.util.Pair;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EnderStorageMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageSelectionPolicy;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageSelectionPolicy.Candidate;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import shetiphian.enderchests.Configs;
import shetiphian.enderchests.EnderChests;
import shetiphian.enderchests.common.item.IOpenable;
import shetiphian.enderchests.common.misc.ChestHelper;
import shetiphian.enderchests.common.misc.StackHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * EnderChests discovery, access and backing for the Ender tab. Every EnderChests type lives in this package; callers
 * reach it only through {@code StorageIntegrations} after the loader check.
 *
 * <ul>
 *   <li>Pouch: the player's own vanilla ender inventory (what {@code ItemEnderPouch.openInventory} shows), refused
 *       when {@code allowEnderPouch} is off.</li>
 *   <li>Bag: the shared owner/code chest {@code ChestHelper.getChest(level, owner, code)}, whose accessible size is
 *       its {@code getContainerSize()} (the backing array may be larger); refused when the bag is corrupted (no owner or
 *       code) or public while {@code allowPublicBags} is off. Like the native bag there is no owner-equals-player
 *       check, so transferred bags keep working.</li>
 * </ul>
 *
 * Worn items are found with EnderChests' own {@code CURIO_SCANNER} (null without Curios), inventory items by scanning
 * the 36 main slots; {@link StorageSelectionPolicy} picks one.
 */
public final class EnderStorageAdapter {
    private static final String CURIO = "curio|";
    private static final String INVENTORY = "inventory|";

    private EnderStorageAdapter() {
    }

    public static boolean isEnderStorage(ItemStack stack) {
        return stack.getItem() instanceof IOpenable;
    }

    /** The opening of the selected pouch or bag, or null when the player carries no usable one. */
    public static BooleanSupplier prepare(ServerPlayer player) {
        Optional<Found> found = select(player);
        if (found.isEmpty()) {
            return null;
        }
        EnderSource source = bind(player, found.get());
        if (source == null) {
            return null;
        }
        ItemStack stack = found.get().stack();
        return () -> EquipmentStorageMenus.openEnder(player, source, stack.getHoverName());
    }

    private record Found(Candidate candidate, String location, ItemStack stack) {
    }

    private static Optional<Found> select(ServerPlayer player) {
        List<Found> found = new ArrayList<>();
        for (IOpenable.Type type : new IOpenable.Type[]{IOpenable.Type.POUCH, IOpenable.Type.BAG}) {
            boolean pouch = type == IOpenable.Type.POUCH;
            Pair<String, ItemStack> worn = scanCurios(player, type);
            if (worn != null && accessible(worn.getSecond(), pouch)) {
                found.add(new Found(new Candidate(pouch, true, 0), worn.getFirst(), worn.getSecond()));
            }
            List<ItemStack> items = player.getInventory().items;
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                if (type.test(stack) && accessible(stack, pouch)) {
                    found.add(new Found(new Candidate(pouch, false, i), INVENTORY + i, stack));
                }
            }
        }
        Optional<Candidate> chosen = StorageSelectionPolicy.select(found.stream().map(Found::candidate).toList());
        return chosen.flatMap(c -> found.stream().filter(f -> f.candidate() == c).findFirst());
    }

    private static Pair<String, ItemStack> scanCurios(ServerPlayer player, IOpenable.Type type) {
        var scanner = EnderChests.CURIO_SCANNER;
        Pair<String, ItemStack> worn = scanner == null ? null : scanner.apply(player, type);
        if (worn == null || worn.getFirst() == null || !worn.getFirst().startsWith(CURIO)
                || worn.getSecond() == null || !type.test(worn.getSecond())) {
            return null;
        }
        return worn;
    }

    /** Mirrors the native open checks (configuration and corrupted bags); never an owner-equals-player rule. */
    private static boolean accessible(ItemStack stack, boolean pouch) {
        if (pouch) {
            return Configs.ACCESS_SETTINGS.allowEnderPouch.get();
        }
        if (Strings.isNullOrEmpty(StackHelper.getOwnerID(stack)) || Strings.isNullOrEmpty(StackHelper.getCode(stack))) {
            return false;
        }
        return !StackHelper.isPublic(stack) || Configs.ACCESS_SETTINGS.allowPublicBags.get();
    }

    private static EnderSource bind(ServerPlayer player, Found found) {
        boolean pouch = found.candidate().pouch();
        int locked = found.candidate().worn() ? -1 : found.candidate().index();
        if (pouch) {
            Container backing = player.getEnderChestInventory();
            return new EnderSource(found.location(), true, null, null, backing, backing.getContainerSize(), locked);
        }
        String owner = StackHelper.getOwnerID(found.stack());
        String code = StackHelper.getCode(found.stack());
        Container backing = ChestHelper.getChest(player.level(), owner, code);
        if (backing == null) {
            return null;
        }
        int capacity = Math.min(backing.getContainerSize(), EnderStorageMenu.MAX_CAPACITY);
        return capacity < 1 ? null : new EnderSource(found.location(), false, owner, code, backing, capacity, locked);
    }

    /** The item now at {@code location}, or empty. */
    private static ItemStack resolve(ServerPlayer player, String location, IOpenable.Type type) {
        if (location.startsWith(INVENTORY)) {
            int index = Integer.parseInt(location.substring(INVENTORY.length()));
            List<ItemStack> items = player.getInventory().items;
            return index >= 0 && index < items.size() ? items.get(index) : ItemStack.EMPTY;
        }
        Pair<String, ItemStack> worn = scanCurios(player, type);
        return worn != null && location.equals(worn.getFirst()) ? worn.getSecond() : ItemStack.EMPTY;
    }

    /** A pouch or bag bound to its location, link (owner/code) and backing at the size it opened with. */
    private record EnderSource(String location, boolean pouch, String owner, String code, Container backing, int capacity,
                               int lockedInventorySlot) implements StorageSource {
        @Override
        public boolean valid(ServerPlayer player) {
            IOpenable.Type type = pouch ? IOpenable.Type.POUCH : IOpenable.Type.BAG;
            ItemStack stack = resolve(player, location, type);
            if (stack.isEmpty() || !type.test(stack) || !accessible(stack, pouch)) {
                return false;
            }
            if (pouch) {
                return backing == player.getEnderChestInventory();
            }
            return Objects.equals(owner, StackHelper.getOwnerID(stack)) && Objects.equals(code, StackHelper.getCode(stack))
                    && ChestHelper.getChest(player.level(), owner, code) == backing
                    && Math.min(backing.getContainerSize(), EnderStorageMenu.MAX_CAPACITY) == capacity;
        }
    }
}
