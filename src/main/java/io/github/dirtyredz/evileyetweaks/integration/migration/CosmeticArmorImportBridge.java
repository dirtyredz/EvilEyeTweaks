package io.github.dirtyredz.evileyetweaks.integration.migration;

import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorImport;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;

import java.util.function.BiFunction;

/**
 * Offers the live cosmetic armour import to the private world migration mod, without either mod compiling against
 * the other. Contract {@value #METHOD} (version 1): a {@code Supplier} of
 * {@code BiFunction<ServerPlayer, CompoundTag, Boolean>}. The compound is a complete owned document
 * ({@code evileye_tweaks:cosmetic_armor_v1} schema, receipt required); the function runs on the server thread and
 * answers true when the player holds that import afterwards (imported now or already).
 */
public final class CosmeticArmorImportBridge {
    public static final String MIGRATION = "evileye_migration";
    public static final String METHOD = "cosmetic_armor_import_v1";

    private CosmeticArmorImportBridge() {
    }

    public static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded(MIGRATION)) {
            return;
        }
        BiFunction<ServerPlayer, CompoundTag, Boolean> importer = CosmeticArmorImport::importInto;
        InterModComms.sendTo(MIGRATION, METHOD, () -> importer);
    }
}
