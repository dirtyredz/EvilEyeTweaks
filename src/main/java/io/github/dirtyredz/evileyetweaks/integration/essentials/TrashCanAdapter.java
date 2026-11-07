package io.github.dirtyredz.evileyetweaks.integration.essentials;

import com.mojang.brigadier.tree.CommandNode;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.function.BooleanSupplier;

/**
 * The panel's Trash Can, offered only where Evil Eye Essentials provides {@code /trashcan}. Essentials keeps owning the
 * feature: the trash is available to a player exactly when the server's live command tree holds {@value #COMMAND} and
 * that player may run it (the same test Evil Eye Client uses to show the button), so Essentials' feature switch and
 * any permission change apply without a second setting here. Tweaks only supplies the embedded menu, a fresh disposal
 * container per opening like Essentials' own. Registered into {@link StorageRules} as {@link StorageKind#TRASH} when
 * Essentials is loaded; names no Essentials type.
 */
public final class TrashCanAdapter implements StorageRules.Adapter {
    public static final String ESSENTIALS = "evileye_essentials";
    public static final String COMMAND = "trashcan";

    private TrashCanAdapter() {
    }

    /** Registers the trash kind when Evil Eye Essentials is loaded. */
    public static void register() {
        if (ModList.get().isLoaded(ESSENTIALS)) {
            StorageRules.register(StorageKind.TRASH, new TrashCanAdapter());
        }
    }

    /** True when {@code player} may use {@code /trashcan} on this server right now. */
    public static boolean allowed(ServerPlayer player) {
        if (player.getServer() == null) {
            return false;
        }
        CommandNode<CommandSourceStack> node = player.getServer().getCommands().getDispatcher().getRoot().getChild(COMMAND);
        return node != null && node.canUse(player.createCommandSourceStack());
    }

    @Override
    public BooleanSupplier prepare(ServerPlayer player) {
        if (!allowed(player)) {
            return null;
        }
        return () -> EquipmentStorageMenus.openTrash(player, Component.translatable("evileye_tweaks.equipment_storage.trash"));
    }

    /** The core builds the trash menu from the opening data. */
    @Override
    public AbstractContainerMenu menuFromNetwork(int containerId, Inventory inventory, int session, RegistryFriendlyByteBuf buf) {
        return null;
    }

    @Override
    public boolean isNested(ItemStack stack) {
        return false;
    }
}
