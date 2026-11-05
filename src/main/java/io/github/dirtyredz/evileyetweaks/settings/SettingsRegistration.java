package io.github.dirtyredz.evileyetweaks.settings;
import io.github.dirtyredz.evileyetweaks.config.*;
import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import io.github.dirtyredz.evileyetweaks.settings.server.*;
import io.github.dirtyredz.evileyetweaks.settings.network.*;
import io.github.dirtyredz.evileyetweaks.integration.essentials.EssentialsSettingsProvider;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

/** Listener wiring and registry ownership; the per-server objects live in {@code settings/server} and run on the logical server thread. */
public final class SettingsRegistration {
    private static final OwnedConfigRegistry REGISTRY=new OwnedConfigRegistry();
    private static final SettingsConnections CONNECTIONS=new SettingsConnections();
    private static SettingsService service;
    private static SettingsPublisher publisher;
    private static SettingsRequests requests;
    private static Map<String,Object> startup=Map.of();
    private SettingsRegistration(){}
    public static void register(IEventBus bus){
        var own=new SpecSettingsAdapter("evileye_tweaks",TweaksConfig.SPEC,values->"",SettingsActivation::of,()->startup).onReconcile(TweaksConfig::reload);
        REGISTRY.register("evileye_tweaks",own);
        bus.addListener(FMLCommonSetupEvent.class,e->e.enqueueWork(()->{
            Map<String,Object> captured=new LinkedHashMap<>();
            own.values().forEach((k,v)->{if(k.startsWith("attributes."))captured.put(k,v);});startup=Map.copyOf(captured);
        }));
        bus.addListener(RegisterPayloadHandlersEvent.class,SettingsNetwork::register);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,net.neoforged.fml.event.config.ModConfigEvent.Reloading.class,event->{
            if(event.getConfig().getSpec()!=TweaksConfig.SPEC)return;
            var server=net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if(server!=null)server.execute(()->server.getPlayerList().getPlayers().forEach(SettingsRegistration::publishPrediction));
        });
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class,e->{
            CONNECTIONS.clear();
            service=new SettingsService(REGISTRY);
            publisher=new SettingsPublisher(service,CONNECTIONS);
            requests=new SettingsRequests(service,CONNECTIONS);
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class,e->{service=null;publisher=null;requests=null;CONNECTIONS.clear();});
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class,event->{
            if(publisher!=null&&event.getEntity() instanceof ServerPlayer player)publisher.tick(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class,event->{
            if(event.getEntity() instanceof ServerPlayer player)publishPrediction(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class,e->{
            UUID id=e.getEntity().getUUID();
            CONNECTIONS.forget(id);
            if(service!=null)service.forget(id);
        });
    }
    public static boolean acceptEssentials(Object value){
        return EssentialsSettingsProvider.accept(value,REGISTRY);
    }
    public static void receive(ServerPlayer player,SettingsWireFormat.Chunk chunk){
        if(requests!=null)requests.receive(player,chunk);
    }
    private static void publishPrediction(ServerPlayer player){
        if(publisher!=null)publisher.publishPrediction(player);
    }
}
