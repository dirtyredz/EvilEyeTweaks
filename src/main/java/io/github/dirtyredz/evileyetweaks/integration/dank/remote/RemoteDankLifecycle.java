package io.github.dirtyredz.evileyetweaks.integration.dank.remote;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Drops the synced Dank view when the client leaves a server, so a later session never reads stale contents. */
@EventBusSubscriber(modid = EvilEyeTweaks.MOD_ID, value = Dist.CLIENT)
public final class RemoteDankLifecycle {
    private RemoteDankLifecycle() {
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RemoteDankContents.clear();
    }
}
