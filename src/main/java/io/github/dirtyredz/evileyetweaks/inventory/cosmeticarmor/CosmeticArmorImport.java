package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Imports a complete owned document (built by the world migration mod from a legacy source) into a live player.
 * Runs on the server thread only. The import happens only when the player's current document is wholly unused; a
 * document already carrying the same receipt counts as imported. Anything else (a different receipt, existing
 * items or flags, an undecodable stack) is refused and nothing changes. Contents and receipt land in one update.
 */
public final class CosmeticArmorImport {
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);

    /** Outcome of one import attempt. */
    public enum Result {
        IMPORTED, ALREADY_IMPORTED, CONFLICT, INVALID, WRONG_THREAD;

        public boolean succeeded() {
            return this == IMPORTED || this == ALREADY_IMPORTED;
        }
    }

    private CosmeticArmorImport() {
    }

    /** The inter-mod callback: true when the player now holds the import (new or already present). */
    public static Boolean importInto(ServerPlayer player, CompoundTag document) {
        Result result = apply(player, document);
        if (!result.succeeded()) {
            LOGGER.warn("Cosmetic armour import for {} refused: {}", player.getGameProfile().getName(), result);
        }
        return result.succeeded();
    }

    public static Result apply(ServerPlayer player, CompoundTag document) {
        if (player.server == null || !player.server.isSameThread()) {
            return Result.WRONG_THREAD;
        }
        CosmeticArmorData incoming;
        try {
            incoming = CosmeticArmorData.decode(document);
        } catch (CosmeticArmorData.InvalidDataException e) {
            return Result.INVALID;
        }
        if (incoming.receipt() == null) {
            return Result.INVALID;
        }
        ItemStack[] decoded = new ItemStack[CosmeticArmorData.SLOTS];
        for (int slot = 0; slot < CosmeticArmorData.SLOTS; slot++) {
            CompoundTag saved = incoming.stack(slot);
            if (saved != null) {
                decoded[slot] = ItemStack.parse(player.registryAccess(), saved).orElse(ItemStack.EMPTY);
                if (decoded[slot].isEmpty()) {
                    return Result.INVALID;
                }
            }
        }
        CosmeticArmorInventory inventory = CosmeticArmorInventory.of(player);
        if (!inventory.readable()) {
            return Result.CONFLICT;
        }
        CosmeticArmorData current = inventory.snapshot();
        if (Objects.equals(current.receipt(), incoming.receipt())) {
            return Result.ALREADY_IMPORTED;
        }
        if (!current.unused() || !inventory.isEmpty()) {
            return Result.CONFLICT;
        }
        inventory.replace(incoming, decoded);
        return Result.IMPORTED;
    }
}
