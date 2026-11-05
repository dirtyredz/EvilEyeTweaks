package io.github.dirtyredz.evileyetweaks.settings.server;

import io.github.dirtyredz.evileyetweaks.config.RemoteGameplaySettings;
import io.github.dirtyredz.evileyetweaks.settings.network.SettingsNetwork;
import io.github.dirtyredz.evileyetweaks.settings.network.SettingsResponsePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;

/** Server-thread pushes: the gameplay prediction projection, and the catalog to subscribed screens, once a second. */
public final class SettingsPublisher {
    private final SettingsService service;
    private final SettingsConnections connections;

    public SettingsPublisher(SettingsService service,SettingsConnections connections){
        this.service=service;this.connections=connections;
    }

    public void tick(ServerPlayer player){
        if(player instanceof FakePlayer||player.tickCount%20!=0||!player.connection.hasChannel(SettingsResponsePayload.TYPE))return;
        publishPrediction(player);
        if(connections.subscribed(player.getUUID())){
            Map<String,Object> catalog=service.catalog(SettingsService.mayEdit(player),0L);
            if(connections.catalogChanged(player.getUUID(),catalog.hashCode()))SettingsNetwork.send(player,catalog);
        }
    }

    public void publishPrediction(ServerPlayer player){
        if(player instanceof FakePlayer||player.connection==null||!player.connection.hasChannel(SettingsResponsePayload.TYPE))return;
        Map<String,Object> projection=RemoteGameplaySettings.local();
        if(connections.predictionChanged(player.getUUID(),projection))
            SettingsNetwork.send(player,Map.of("kind","prediction","session",service.session(),"values",projection));
    }
}
