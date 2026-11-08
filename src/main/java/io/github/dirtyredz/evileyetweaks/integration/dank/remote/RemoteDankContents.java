package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side copy of the contents of the Dank Storages the player carries, keyed by Dank frequency id. A dedicated
 * server keeps Dank contents in server-only saved data, so the client's own Dank item handler is always empty; this
 * store (filled by {@link DankContentsPayload}) lets {@link RemoteDankHandler} answer instead. Names no Dank type.
 * Replaced wholesale on every payload, so a Dank the player no longer carries disappears.
 */
public final class RemoteDankContents {
    private static volatile Map<Integer, List<ItemStack>> contents = Map.of();

    private RemoteDankContents() {
    }

    /** Replaces everything with the server's latest view. */
    public static void replace(Map<Integer, List<ItemStack>> next) {
        contents = Map.copyOf(new HashMap<>(next));
    }

    public static void clear() {
        contents = Map.of();
    }

    /** The synced stacks of the Dank with this frequency, or null when the server has not reported it. */
    @Nullable
    public static List<ItemStack> get(int frequency) {
        return contents.get(frequency);
    }
}
