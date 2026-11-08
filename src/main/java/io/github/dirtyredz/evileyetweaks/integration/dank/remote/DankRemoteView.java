package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import tfar.dankstorage.item.DankItem;

import java.util.List;

/**
 * Makes a carried Dank Storage readable by client-side inventory scans on a dedicated server.
 *
 * <p>Dank Storage's item handler on the client is empty whenever there is no local server (its lookup needs
 * {@code ServerLifecycleHooks.getCurrentServer()}), so Building Gadgets 2's preview coloured a gadget red while the
 * blocks sat in a Dank. We register a provider for every Dank item <em>ahead of</em> Dank's own (mods.toml orders
 * Tweaks before {@code dankstorage}); it answers only on a client with no local server and only for a Dank the server
 * reported, otherwise it returns null and Dank's provider runs as before. The server stays the authority: it still
 * performs the real extraction. Loader-gated; this and the producer are the only classes here naming Dank types.
 */
public final class DankRemoteView {
    public static final String DANK_STORAGE = "dankstorage";

    private DankRemoteView() {
    }

    /** Registers the producer and the capability provider when Dank Storage is loaded. */
    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded(DANK_STORAGE)) {
            return;
        }
        modBus.addListener(RegisterCapabilitiesEvent.class, DankRemoteView::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, DankContentsProducer::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, DankContentsProducer::onLoggedOut);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof DankItem) {
                event.registerItem(Capabilities.ItemHandler.ITEM, (stack, context) -> viewOf(stack), item);
            }
        }
    }

    /** A read-only view of the synced contents, or null to let Dank's own provider answer. */
    public static IItemHandler viewOf(ItemStack stack) {
        if (ServerLifecycleHooks.getCurrentServer() != null) {
            return null;
        }
        List<ItemStack> synced = RemoteDankContents.get(DankItem.getFrequency(stack));
        return synced == null ? null : new RemoteDankHandler(synced);
    }
}
