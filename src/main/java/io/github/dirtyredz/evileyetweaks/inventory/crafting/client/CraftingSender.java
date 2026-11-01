package io.github.dirtyredz.evileyetweaks.inventory.crafting.client;

import io.github.dirtyredz.evileyetweaks.inventory.crafting.CraftingAction;
import io.github.dirtyredz.evileyetweaks.inventory.crafting.CraftingActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client half of the crafting protocol, handed to Evil Eye Client as a plain
 * {@code BiPredicate<String, Integer>} (action id, menu slot). Loaded only on a physical client.
 */
public final class CraftingSender {
    private CraftingSender() {
    }

    /**
     * Asks the server to perform {@code actionId} in the open menu.
     *
     * @return false when the action is unknown, no menu is open, or the server lacks Evil Eye Tweaks'
     *         crafting channel (the caller then leaves the key press to others)
     */
    public static boolean send(String actionId, Integer slot) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (CraftingAction.byId(actionId) == null || minecraft.player == null || connection == null
                || !connection.hasChannel(CraftingActionPayload.TYPE)) {
            return false;
        }
        PacketDistributor.sendToServer(new CraftingActionPayload(minecraft.player.containerMenu.containerId, actionId,
                slot == null ? -1 : slot));
        return true;
    }
}
