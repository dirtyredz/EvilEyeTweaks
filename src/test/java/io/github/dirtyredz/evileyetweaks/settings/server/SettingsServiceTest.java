package io.github.dirtyredz.evileyetweaks.settings.server;
import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SettingsServiceTest {
    private static Map<String,Object> edit(SettingsService service,SettingsFixture fixture,long id,long revision){
        return Map.of("kind","edit","request",id,"session",service.session(),"provider",fixture.adapter.id,
            "fingerprint",fixture.adapter.fingerprint(),"revision",revision,"patch",Map.of("low",3));
    }
    @Test void permissionsRevisionReplayAndSessionAreCheckedEveryWrite(){
        var f=new SettingsFixture("evileye_tweaks");var registry=new OwnedConfigRegistry();registry.register(f.adapter.id,f.adapter);
        var service=new SettingsService(registry);UUID player=UUID.randomUUID();long revision=f.adapter.revision();
        assertEquals("permission",service.handle(player,false,edit(service,f,1,revision)).get("status"));
        assertEquals(0,f.saves);
        assertEquals("success",service.handle(player,true,edit(service,f,2,revision)).get("status"));
        assertEquals(1,f.saves);
        assertEquals("invalid",service.handle(player,true,edit(service,f,2,revision)).get("status"));
        assertEquals("conflict",service.handle(player,true,edit(service,f,3,revision)).get("status"));
        var stale=new LinkedHashMap<>(edit(service,f,4,f.adapter.revision()));stale.put("session","old");
        assertEquals("unavailable",service.handle(player,true,stale).get("status"));
        assertEquals("permission",service.handle(player,false,edit(service,f,5,f.adapter.revision())).get("status"));
    }
    @Test void providerCommitsAreIndependent(){
        var a=new SettingsFixture("evileye_tweaks");var b=new SettingsFixture("evileye_essentials");b.fail=true;
        var registry=new OwnedConfigRegistry();registry.register(a.adapter.id,a.adapter);registry.register(b.adapter.id,b.adapter);
        var service=new SettingsService(registry);UUID player=UUID.randomUUID();
        assertEquals("success",service.handle(player,true,edit(service,a,1,a.adapter.revision())).get("status"));
        assertEquals("failure",service.handle(player,true,edit(service,b,2,b.adapter.revision())).get("status"));
        assertEquals(3,a.adapter.values().get("low"));assertEquals(1,b.adapter.values().get("low"));
    }
}

