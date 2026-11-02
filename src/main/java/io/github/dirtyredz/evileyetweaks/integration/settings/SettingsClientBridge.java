package io.github.dirtyredz.evileyetweaks.integration.settings;
import io.github.dirtyredz.evileyetweaks.settings.network.*;
import io.github.dirtyredz.evileyetweaks.config.RemoteGameplaySettings;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.*;
import net.neoforged.fml.event.lifecycle.*;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import java.util.function.*;

public final class SettingsClientBridge {
    private static Consumer<Map<String,Object>> sink=message->{};
    private static final SettingsWireFormat.Assembly assembly=new SettingsWireFormat.Assembly();
    private static Object connection;
    private static long message;
    private SettingsClientBridge(){}
    public static void register(IEventBus bus){
        SettingsNetwork.clientReceiver=SettingsClientBridge::receive;
        bus.addListener(InterModEnqueueEvent.class,SettingsClientBridge::enqueue);
        bus.addListener(InterModProcessEvent.class,SettingsClientBridge::process);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,e->clear());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class,e->clear());
    }
    private static void clear(){assembly.clear();connection=null;RemoteGameplaySettings.clear();sink.accept(Map.of("kind","disconnect"));}
    private static boolean send(Map<String,Object> request){
        var client=Minecraft.getInstance();
        if(client.getConnection()==null||!client.getConnection().hasChannel(SettingsRequestPayload.TYPE))return false;
        for(var chunk:SettingsWireFormat.chunks(++message,request))PacketDistributor.sendToServer(new SettingsRequestPayload(chunk));
        return true;
    }
    private static void enqueue(InterModEnqueueEvent event){
        if(ModList.get().isLoaded("evileye_client"))
            InterModComms.sendTo("evileye_client","settings_send_v1",()->(Function<Map<String,Object>,Boolean>)SettingsClientBridge::send);
    }
    @SuppressWarnings("unchecked")
    private static void process(InterModProcessEvent event){
        event.getIMCStream().filter(m->m.senderModId().equals("evileye_client")&&m.method().equals("settings_sink_v1"))
            .forEach(m->{if(m.messageSupplier().get() instanceof Consumer<?> c)sink=(Consumer<Map<String,Object>>)c;});
    }
    @SuppressWarnings("unchecked")
    private static void receive(Object sourceConnection,SettingsWireFormat.Chunk chunk){
        var current=Minecraft.getInstance().getConnection();
        if(current==null||current.getConnection()!=sourceConnection)return;
        if(connection!=current){assembly.clear();RemoteGameplaySettings.clear();connection=current;}
        try{
            Map<String,Object> value=assembly.accept(chunk,System.currentTimeMillis());
            if(value==null)return;
            if("prediction".equals(value.get("kind"))&&value.get("values") instanceof Map<?,?> projection)
                RemoteGameplaySettings.accept((Map<String,Object>)projection);
            else sink.accept(value);
        }catch(IllegalArgumentException ex){assembly.clear();sink.accept(Map.of("kind","unavailable","message","Malformed settings response"));}
    }
}
