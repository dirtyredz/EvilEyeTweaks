package io.github.dirtyredz.evileyetweaks;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.doors.RedstoneDoorHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Registration only: configuration and feature listeners. Feature logic lives in its own package. */
@Mod(EvilEyeTweaks.MOD_ID)
public final class EvilEyeTweaks {
    public static final String MOD_ID = "evileye_tweaks";

    public EvilEyeTweaks(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TweaksConfig.SPEC);
        modBus.addListener(ModConfigEvent.Loading.class, TweaksConfig::onConfigEvent);
        modBus.addListener(ModConfigEvent.Reloading.class, TweaksConfig::onConfigEvent);
        NeoForge.EVENT_BUS.addListener(BlockEvent.NeighborNotifyEvent.class, RedstoneDoorHandler::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, RedstoneDoorHandler::onLevelUnload);
    }
}
