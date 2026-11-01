package io.github.dirtyredz.evileyetweaks;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.doors.RedstoneDoorHandler;
import io.github.dirtyredz.evileyetweaks.entity.attributes.AttributeLimits;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import io.github.dirtyredz.evileyetweaks.entity.pets.Pets;
import io.github.dirtyredz.evileyetweaks.food.FoodSnapshotProducer;
import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import io.github.dirtyredz.evileyetweaks.inventory.crafting.CraftingActions;
import io.github.dirtyredz.evileyetweaks.network.TweaksNetwork;
import io.github.dirtyredz.evileyetweaks.pickup.PickupReceiptProducer;
import io.github.dirtyredz.evileyetweaks.world.time.DayClock;
import io.github.dirtyredz.evileyetweaks.world.trees.LeafDecayScheduler;
import io.github.dirtyredz.evileyetweaks.world.trees.TreeFeller;
import io.github.dirtyredz.evileyetweaks.world.trees.TreeFellingCommand;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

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

        modBus.addListener(RegisterPayloadHandlersEvent.class, TweaksNetwork::register);
        modBus.addListener(InterModProcessEvent.class, ClientSinks::onProcess);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ItemEntityPickupEvent.Pre.class, PickupReceiptProducer::onPickupStart);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ItemEntityPickupEvent.Pre.class, PickupReceiptProducer::onPickupEnd);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, FoodSnapshotProducer::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, FoodSnapshotProducer::onLoggedOut);

        // Wave 4: each feature registers its own listeners (flat bedrock and orb clumping are mixin-only).
        AttributeLimits.register(modBus);
        DayClock.register();
        MobDespawnHooks.register();
        Pets.register();
        TreeFeller.register();
        LeafDecayScheduler.register();
        TreeFellingCommand.register();

        // Wave 3: crafting-grid actions requested by Evil Eye Client.
        CraftingActions.register();
    }
}
