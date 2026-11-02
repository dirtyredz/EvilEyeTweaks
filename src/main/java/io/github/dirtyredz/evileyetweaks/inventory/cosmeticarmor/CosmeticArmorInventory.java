package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * One player's four cosmetic armour stacks and skin flags (storage order feet, legs, chest, head). The live
 * inventory is cached per player object and written back to the player's persistent data on every change, so a
 * save at any moment holds the current contents; the import receipt and legacy metadata ride along untouched.
 * Cosmetic stacks are never equipped: they grant no attributes, effects or protection.
 */
public final class CosmeticArmorInventory implements Container {
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);
    private static final Map<ServerPlayer, CosmeticArmorInventory> LIVE = new WeakHashMap<>();
    /** Storage index for each armour position. */
    public static final EquipmentSlot[] STORAGE_SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    private final ServerPlayer owner;
    private final ItemStack[] stacks = new ItemStack[CosmeticArmorData.SLOTS];
    private final boolean readable;
    private CosmeticArmorData meta;

    private CosmeticArmorInventory(ServerPlayer owner) {
        this.owner = owner;
        java.util.Arrays.fill(stacks, ItemStack.EMPTY);
        CosmeticArmorData data;
        boolean ok = true;
        try {
            data = CosmeticArmorData.read(owner.getPersistentData());
            HolderLookup.Provider registries = owner.registryAccess();
            for (int slot = 0; slot < CosmeticArmorData.SLOTS; slot++) {
                CompoundTag saved = data.stack(slot);
                if (saved != null) {
                    ItemStack stack = ItemStack.parse(registries, saved).orElse(ItemStack.EMPTY);
                    if (stack.isEmpty()) {
                        throw new CosmeticArmorData.InvalidDataException("slot " + slot + " does not decode: " + saved);
                    }
                    stacks[slot] = stack;
                }
            }
        } catch (CosmeticArmorData.InvalidDataException e) {
            LOGGER.error("Cosmetic armour of {} cannot be read and is left untouched: {}", owner.getGameProfile().getName(), e.getMessage());
            data = CosmeticArmorData.EMPTY;
            java.util.Arrays.fill(stacks, ItemStack.EMPTY);
            ok = false;
        }
        this.meta = data;
        this.readable = ok;
    }

    /** The live inventory of {@code player}, loaded from its persistent data on first use. */
    public static CosmeticArmorInventory of(ServerPlayer player) {
        synchronized (LIVE) {
            return LIVE.computeIfAbsent(player, CosmeticArmorInventory::new);
        }
    }

    /** Forget the cached inventory (the persistent data stays authoritative). */
    static void forget(ServerPlayer player) {
        synchronized (LIVE) {
            LIVE.remove(player);
        }
    }

    public ServerPlayer owner() {
        return owner;
    }

    /** False when the stored document could not be decoded; nothing may be placed and nothing is written. */
    public boolean readable() {
        return readable;
    }

    public CosmeticArmorData snapshot() {
        return meta;
    }

    public int skinMask() {
        return meta.skinMask();
    }

    public boolean skin(int storageSlot) {
        return meta.skin(storageSlot);
    }

    public void setSkinMask(int mask) {
        if (!readable || mask == meta.skinMask()) {
            return;
        }
        meta = meta.withSkinMask(mask & 0xF);
        setChanged();
    }

    /** Replaces the whole document (import); the caller has validated it. */
    void replace(CosmeticArmorData data, ItemStack[] decoded) {
        meta = data;
        for (int slot = 0; slot < CosmeticArmorData.SLOTS; slot++) {
            stacks[slot] = decoded[slot] == null ? ItemStack.EMPTY : decoded[slot];
        }
        setChanged();
    }

    @Override
    public int getContainerSize() {
        return CosmeticArmorData.SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks[slot];
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = stacks[slot];
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) {
            stacks[slot] = ItemStack.EMPTY;
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = stacks[slot];
        stacks[slot] = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        stacks[slot] = stack;
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        if (!readable) {
            return;
        }
        CompoundTag[] saved = new CompoundTag[CosmeticArmorData.SLOTS];
        HolderLookup.Provider registries = owner.registryAccess();
        for (int slot = 0; slot < CosmeticArmorData.SLOTS; slot++) {
            if (!stacks[slot].isEmpty()) {
                Tag tag = stacks[slot].save(registries);
                saved[slot] = (CompoundTag) tag;
            }
        }
        meta = new CosmeticArmorData(saved, meta.skinMask(), meta.receipt(), meta.legacy());
        meta.write(owner.getPersistentData());
        CosmeticArmorSync.changed(this);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && !owner.isRemoved();
    }

    @Override
    public void clearContent() {
        java.util.Arrays.fill(stacks, ItemStack.EMPTY);
        setChanged();
    }
}
