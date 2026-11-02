package io.github.dirtyredz.evileyetweaks.settings.server;

import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import java.util.*;

/** Thread-confined per-server service. Requests cannot name files or register providers. */
public final class SettingsService {
    private final OwnedConfigRegistry registry;
    private final String session=UUID.randomUUID().toString();
    private final Map<UUID,Long> requests=new HashMap<>();
    public SettingsService(OwnedConfigRegistry registry){this.registry=registry;}
    public String session(){return session;}
    public void forget(UUID player){requests.remove(player);}
    public static boolean mayEdit(net.minecraft.server.level.ServerPlayer player){
        var server=player.server;
        return SettingsEditPolicy.mayEdit(!server.isDedicatedServer(),server.isSingleplayerOwner(player.getGameProfile()),player.hasPermissions(2)?2:0);
    }
    public Map<String,Object> handle(net.minecraft.server.level.ServerPlayer player,Map<String,Object> request){
        return handle(player.getUUID(),mayEdit(player),request);
    }
    public Map<String,Object> catalog(boolean editable,long request) {
        Map<String,Object> providers=new LinkedHashMap<>();
        try {registry.providers().forEach(p->providers.put(p.id,p.snapshot(editable)));}
        catch(IllegalArgumentException ex){return Map.of("kind","unavailable","request",request,"message","Unsupported size: settings exceed protocol limits");}
        return Map.of("kind","catalog","session",session,"request",request,"providers",providers);
    }
    @SuppressWarnings("unchecked")
    public Map<String,Object> handle(UUID player,boolean editable,Map<String,Object> request) {
        Object idValue=request.get("request");
        if(!(idValue instanceof Long id)||id<=requests.getOrDefault(player,0L))
            return result("invalid","Stale request",0,editable);
        requests.put(player,id);
        if("catalog".equals(request.get("kind")))return catalog(editable,id);
        if(!"edit".equals(request.get("kind")))return result("invalid","Unknown request kind",id,editable);
        if(!session.equals(request.get("session")))return result("unavailable","Stale server session",id,editable);
        if(!editable)return result("permission","Requires host ownership or operator level 2",id,false);
        if(!(request.get("provider") instanceof String providerId))return result("invalid","Missing provider",id,editable);
        var provider=registry.get(providerId);
        if(provider==null)return result("unavailable","Provider unavailable",id,editable);
        if(!provider.fingerprint().equals(request.get("fingerprint")))return result("conflict","Schema changed",id,editable);
        if(!(request.get("revision") instanceof Long revision)||revision!=provider.revision())
            return result("conflict","Config changed; review drafts and explicitly retry",id,editable);
        if(!(request.get("patch") instanceof Map<?,?> patch)||patch.size()>4096)
            return result("invalid","Invalid patch",id,editable);
        String error=provider.commit((Map<String,Object>)patch);
        return result(error.isEmpty()?"success":"failure",error.isEmpty()?"Saved":error,id,editable);
    }
    private Map<String,Object> result(String status,String message,long id,boolean editable) {
        Map<String,Object> out=new LinkedHashMap<>(catalog(editable,id));
        out.put("kind","result");out.put("status",status);out.put("message",message);return out;
    }
}
