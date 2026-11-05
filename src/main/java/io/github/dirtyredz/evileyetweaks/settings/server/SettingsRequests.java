package io.github.dirtyredz.evileyetweaks.settings.server;

import io.github.dirtyredz.evileyetweaks.settings.network.SettingsNetwork;
import io.github.dirtyredz.evileyetweaks.settings.network.SettingsWireFormat;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;

/** Reassembles chunked client requests on the server thread and answers them through the {@link SettingsService}. */
public final class SettingsRequests {
    private final SettingsService service;
    private final SettingsConnections connections;

    public SettingsRequests(SettingsService service,SettingsConnections connections){
        this.service=service;this.connections=connections;
    }

    public void receive(ServerPlayer player,SettingsWireFormat.Chunk chunk){
        UUID id=player.getUUID();
        try{
            Map<String,Object> request=connections.assembly(id).accept(chunk,System.currentTimeMillis());
            if(request==null)return;
            if("unsubscribe".equals(request.get("kind"))){connections.unsubscribe(id);return;}
            connections.subscribe(id);
            SettingsNetwork.send(player,service.handle(player,request));
        }catch(IllegalArgumentException ex){
            connections.dropAssembly(id);
            SettingsNetwork.send(player,Map.of("kind","unavailable","message","Malformed settings request"));
        }
    }
}
