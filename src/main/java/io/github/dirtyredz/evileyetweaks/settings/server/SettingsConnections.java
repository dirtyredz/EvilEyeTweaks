package io.github.dirtyredz.evileyetweaks.settings.server;

import io.github.dirtyredz.evileyetweaks.settings.network.SettingsWireFormat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-connection settings state, all keyed by player UUID, dropped together by {@link #forget} and {@link #clear}. */
public final class SettingsConnections {
    private final Map<UUID,SettingsWireFormat.Assembly> assemblies=new HashMap<>();
    private final Map<UUID,Map<String,Object>> predictions=new HashMap<>();
    private final Map<UUID,Integer> published=new HashMap<>();
    private final Set<UUID> subscribers=new HashSet<>();

    /** The partially received request for this player, created on first use. */
    public SettingsWireFormat.Assembly assembly(UUID player){
        return assemblies.computeIfAbsent(player,id->new SettingsWireFormat.Assembly());
    }
    public void dropAssembly(UUID player){assemblies.remove(player);}
    public void subscribe(UUID player){subscribers.add(player);}
    public void unsubscribe(UUID player){subscribers.remove(player);}
    public boolean subscribed(UUID player){return subscribers.contains(player);}
    /** Records the last prediction sent; true when {@code projection} differs from it. */
    public boolean predictionChanged(UUID player,Map<String,Object> projection){
        return !projection.equals(predictions.put(player,projection));
    }
    /** Records the last catalog hash sent; true when {@code hash} differs from it. */
    public boolean catalogChanged(UUID player,int hash){
        Integer previous=published.put(player,hash);
        return previous==null||previous!=hash;
    }
    public void forget(UUID player){
        assemblies.remove(player);predictions.remove(player);published.remove(player);subscribers.remove(player);
    }
    public void clear(){
        assemblies.clear();predictions.clear();published.clear();subscribers.clear();
    }
}
