package io.github.dirtyredz.evileyetweaks.settings.server;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SettingsConnectionsTest {
    private static void fill(SettingsConnections c,UUID id){
        c.assembly(id);c.subscribe(id);c.predictionChanged(id,Map.of("a",1));c.catalogChanged(id,7);
    }
    @Test void forgetDropsEveryMapForThatPlayerOnly(){
        var c=new SettingsConnections();UUID a=UUID.randomUUID(),b=UUID.randomUUID();
        fill(c,a);fill(c,b);
        c.forget(a);
        assertFalse(c.subscribed(a));assertTrue(c.subscribed(b));
        assertTrue(c.predictionChanged(a,Map.of("a",1)),"prediction forgotten");assertFalse(c.predictionChanged(b,Map.of("a",1)));
        assertTrue(c.catalogChanged(a,7),"catalog hash forgotten");assertFalse(c.catalogChanged(b,7));
        assertNotSame(c.assembly(b),c.assembly(a));
    }
    @Test void clearDropsEveryPlayer(){
        var c=new SettingsConnections();UUID a=UUID.randomUUID();fill(c,a);
        var before=c.assembly(a);c.clear();
        assertFalse(c.subscribed(a));assertTrue(c.predictionChanged(a,Map.of("a",1)));assertTrue(c.catalogChanged(a,7));
        assertNotSame(before,c.assembly(a));
    }
    @Test void changeDetectionReportsOnlyDifferences(){
        var c=new SettingsConnections();UUID a=UUID.randomUUID();
        assertTrue(c.catalogChanged(a,1));assertFalse(c.catalogChanged(a,1));assertTrue(c.catalogChanged(a,2));
        assertTrue(c.predictionChanged(a,Map.of()));assertFalse(c.predictionChanged(a,Map.of()));assertTrue(c.predictionChanged(a,Map.of("k",true)));
    }
    @Test void dropAssemblyAndUnsubscribeAreIndependent(){
        var c=new SettingsConnections();UUID a=UUID.randomUUID();fill(c,a);var first=c.assembly(a);
        c.dropAssembly(a);assertTrue(c.subscribed(a));assertNotSame(first,c.assembly(a));
        c.unsubscribe(a);assertFalse(c.subscribed(a));
    }
}
