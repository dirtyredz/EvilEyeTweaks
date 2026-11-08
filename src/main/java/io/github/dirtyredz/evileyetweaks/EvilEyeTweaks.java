package io.github.dirtyredz.evileyetweaks;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.doors.RedstoneDoorHandler;
import io.github.dirtyredz.evileyetweaks.entity.attributes.AttributeLimits;
import io.github.dirtyredz.evileyetweaks.entity.despawn.MobDespawnHooks;
import io.github.dirtyredz.evileyetweaks.entity.pets.Pets;
import io.github.dirtyredz.evileyetweaks.entity.slowfall.SlowFalling;
import io.github.dirtyredz.evileyetweaks.food.FoodSnapshotProducer;
import io.github.dirtyredz.evileyetweaks.integration.InterModMessages;
import io.github.dirtyredz.evileyetweaks.integration.client.EquipmentClientBridge;
import io.github.dirtyredz.evileyetweaks.integration.migration.CosmeticArmorImportBridge;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorLifecycle;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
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
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.loading.FMLEnvironment;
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
        io.github.dirtyredz.evileyetweaks.settings.SettingsRegistration.register(modBus);
        modBus.addListener(ModConfigEvent.Loading.class, TweaksConfig::onConfigEvent);
        modBus.addListener(ModConfigEvent.Reloading.class, TweaksConfig::onConfigEvent);
        NeoForge.EVENT_BUS.addListener(BlockEvent.NeighborNotifyEvent.class, RedstoneDoorHandler::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, RedstoneDoorHandler::onLevelUnload);

        modBus.addListener(RegisterPayloadHandlersEvent.class, TweaksNetwork::register);
        modBus.addListener(InterModProcessEvent.class, InterModMessages::onProcess);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ItemEntityPickupEvent.Pre.class, PickupReceiptProducer::onPickupStart);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ItemEntityPickupEvent.Pre.class, PickupReceiptProducer::onPickupEnd);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, FoodSnapshotProducer::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, FoodSnapshotProducer::onLoggedOut);

        // Wave 4: each feature registers its own listeners (flat bedrock and orb clumping are mixin-only).
        AttributeLimits.register(modBus);
        DayClock.register();
        MobDespawnHooks.register();
        Pets.register();
        SlowFalling.register();
        TreeFeller.register();
        LeafDecayScheduler.register();
        TreeFellingCommand.register();

        // Equipment panel: owned cosmetic armour and the combined equipment menu (screen supplied by Evil Eye Client).
        EquipmentMenus.register(modBus);
        io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus.register(modBus);
        io.github.dirtyredz.evileyetweaks.integration.storage.StorageIntegrations.register();
        io.github.dirtyredz.evileyetweaks.integration.dank.remote.DankRemoteView.register(modBus);
        io.github.dirtyredz.evileyetweaks.integration.essentials.TrashCanAdapter.register();
        io.github.dirtyredz.evileyetweaks.integration.ArsNouveauIntegration.register();
        io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions.register();
        io.github.dirtyredz.evileyetweaks.inventory.transfer.MenuTransfers.register();
        io.github.dirtyredz.evileyetweaks.inventory.sorting.MenuSorting.register();
        io.github.dirtyredz.evileyetweaks.inventory.refill.AutoRefill.register();
        io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions.register();
        CosmeticArmorLifecycle.register();
        modBus.addListener(InterModEnqueueEvent.class, CosmeticArmorImportBridge::enqueue);
        if (FMLEnvironment.dist.isClient()) {
            EquipmentClientBridge.register(modBus);
            io.github.dirtyredz.evileyetweaks.integration.client.EquipmentStorageClientBridge.register(modBus);
            io.github.dirtyredz.evileyetweaks.integration.settings.SettingsClientBridge.register(modBus);
            io.github.dirtyredz.evileyetweaks.integration.client.TransferClientBridge.register(modBus);
            io.github.dirtyredz.evileyetweaks.integration.client.SortClientBridge.register(modBus);
            io.github.dirtyredz.evileyetweaks.integration.client.RecipeFillClientBridge.register(modBus);
            modBus.addListener(InterModEnqueueEvent.class, io.github.dirtyredz.evileyetweaks.integration.client.RefillClientBridge::enqueue);
        }
    }
}
