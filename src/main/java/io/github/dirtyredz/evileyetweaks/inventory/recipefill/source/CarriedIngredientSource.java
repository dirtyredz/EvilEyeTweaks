package io.github.dirtyredz.evileyetweaks.inventory.recipefill.source;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * One carried storage bound for a single recipe fill: the backpack or Ender Pouch a provider selected, its accessible
 * slots copied at binding time, and the only write it allows (withdrawals). Built by a loader-gated storage adapter on
 * the server thread; names no storage-mod type. Nothing here opens a menu or initialises storage.
 */
public interface CarriedIngredientSource {
    /** Copies of the source's slots, in withdrawal order; index = the source's own slot index into this list. */
    List<ItemStack> contents();

    /** True when slot {@code index} may give up items (accessible, not infinite, plain physical storage). */
    boolean withdrawable(int index);

    /** The physical object the withdrawals write to; two sources over the same backing are one source. */
    Object backing();

    /** Player inventory index (0..35) of the carrier item, so it is never an ingredient or a destination; -1 when worn. */
    int carrierInventorySlot();

    /**
     * True while the same carrier is at the same place over the same backing and every slot still holds exactly
     * what {@link #contents()} copied. Checked immediately before the first write.
     */
    boolean unchanged(ServerPlayer player);

    /**
     * Writes the planned withdrawals ({@code index -> remaining stack}) in one step. Called only after
     * {@link #unchanged} and after every other preflight passed; must not insert, void or move anything else.
     */
    void withdraw(Map<Integer, ItemStack> remaining);
}
