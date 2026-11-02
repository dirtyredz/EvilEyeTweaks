package io.github.dirtyredz.evileyetweaks.config;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class EffectiveTweaksSettingsTest {
    @Test void remoteProjectionIsLogicalClientOnlyAndClearsAcrossConnections(){
        var local=new RemoteGameplaySettings.Values(3,true,3,true);
        try{
            RemoteGameplaySettings.accept(Map.of("slowFall",7d,"fuel",false,"radius",9d,"sweep",false));
            assertEquals(7,EffectiveTweaksSettings.select(true,local).slowFall());
            assertEquals(local,EffectiveTweaksSettings.select(false,local));
            RemoteGameplaySettings.clear();assertEquals(local,EffectiveTweaksSettings.select(true,local));
            RemoteGameplaySettings.accept(Map.of("slowFall",1d,"fuel",true,"radius",1d,"sweep",true));
            assertEquals(1,EffectiveTweaksSettings.select(true,local).slowFall());
        }finally{RemoteGameplaySettings.clear();}
    }
}

