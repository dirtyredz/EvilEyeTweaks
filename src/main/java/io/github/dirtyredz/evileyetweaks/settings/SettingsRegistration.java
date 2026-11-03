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

/** Lifecycle and network glue; all service reads/commits run on the logical server thread. */
public final class SettingsRegistration {
    private static final OwnedConfigRegistry REGISTRY=new OwnedConfigRegistry();
    private static SettingsService service;
    private static final Map<UUID,SettingsWireFormat.Assembly> assemblies=new HashMap<>();
    private static final Map<UUID,Map<String,Object>> predictions=new HashMap<>();
    private static final Map<UUID,Integer> published=new HashMap<>();
    private static final Set<UUID> subscribers=new HashSet<>();
    private static Map<String,Object> startup=Map.of();
    private SettingsRegistration(){}
    public static void register(IEventBus bus){
        var own=new SpecSettingsAdapter("evileye_tweaks",TweaksConfig.SPEC,values->"",SettingsRegistration::activation,()->startup).onReconcile(TweaksConfig::reload);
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
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class,e->{service=new SettingsService(REGISTRY);assemblies.clear();predictions.clear();published.clear();subscribers.clear();});
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class,e->{service=null;assemblies.clear();predictions.clear();published.clear();subscribers.clear();});
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class,SettingsRegistration::tick);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class,event->{
            if(event.getEntity() instanceof ServerPlayer player)publishPrediction(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class,e->{
            UUID id=e.getEntity().getUUID();assemblies.remove(id);predictions.remove(id);published.remove(id);subscribers.remove(id);
            if(service!=null)service.forget(id);
        });
    }
    public static boolean acceptEssentials(Object value){
        return EssentialsSettingsProvider.accept(value,REGISTRY);
    }
    public static String activation(String path){
        if(path.startsWith("attributes."))return "Needs process restart on server and client; coordinate startup configs";
        if(path.startsWith("bedrock."))return "Server-only: newly generated terrain";
        if(path.startsWith("trees."))return "Server-only: new scheduling decisions; queued work may finish";
        return "Next applicable tick/event";
    }
    public static void receive(ServerPlayer player,SettingsWireFormat.Chunk chunk){
        if(service==null)return;
        try{
            Map<String,Object> request=assemblies.computeIfAbsent(player.getUUID(),id->new SettingsWireFormat.Assembly()).accept(chunk,System.currentTimeMillis());
            if(request==null)return;
            if("unsubscribe".equals(request.get("kind"))){subscribers.remove(player.getUUID());return;}
            subscribers.add(player.getUUID());
            SettingsNetwork.send(player,service.handle(player,request));
        }catch(IllegalArgumentException ex){
            assemblies.remove(player.getUUID());
            SettingsNetwork.send(player,Map.of("kind","unavailable","message","Malformed settings request"));
        }
    }
    private static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer player)||service==null
                ||player instanceof net.neoforged.neoforge.common.util.FakePlayer||player.tickCount%20!=0
                ||!player.connection.hasChannel(SettingsResponsePayload.TYPE))return;
        publishPrediction(player);
        if(subscribers.contains(player.getUUID())){
            Map<String,Object> catalog=service.catalog(SettingsService.mayEdit(player),0L);
            int hash=catalog.hashCode();
            if(!Objects.equals(published.put(player.getUUID(),hash),hash))SettingsNetwork.send(player,catalog);
        }
    }
    private static void publishPrediction(ServerPlayer player){
        if(service==null||player instanceof net.neoforged.neoforge.common.util.FakePlayer
                ||player.connection==null||!player.connection.hasChannel(SettingsResponsePayload.TYPE))return;
        Map<String,Object> projection=RemoteGameplaySettings.local();
        if(!projection.equals(predictions.put(player.getUUID(),projection)))
            SettingsNetwork.send(player,Map.of("kind","prediction","session",service.session(),"values",projection));
    }
}
