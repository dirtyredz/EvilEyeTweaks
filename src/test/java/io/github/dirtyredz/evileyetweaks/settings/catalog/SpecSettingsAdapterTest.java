package io.github.dirtyredz.evileyetweaks.settings.catalog;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SpecSettingsAdapterTest {
    @Test void discoversCurrentSpecAndContributedSpecs(){
        var own=new SpecSettingsAdapter("evileye_tweaks",TweaksConfig.SPEC,v->"",p->"Live",Map::of);
        assertTrue(own.schema().containsKey("movement.slowFallingMinDrop"));assertTrue(own.schema().containsKey("sorting.enabled"));
        assertTrue(own.schema().keySet().containsAll(SettingsMetadata.paths()));
        var fixture=new SettingsFixture("evileye_essentials");var registry=new OwnedConfigRegistry();
        assertFalse(registry.register("unknown",fixture.adapter));assertFalse(registry.register("evileye_tweaks",fixture.adapter));
        assertTrue(registry.register("evileye_essentials",fixture.adapter));assertFalse(registry.register("evileye_essentials",fixture.adapter));
    }
    @Test void fullProposalIsValidatedBeforeAnyMutation(){
        var f=new SettingsFixture("evileye_tweaks");var before=f.adapter.values();
        assertFalse(f.adapter.commit(Map.of("low",10,"high",3)).isEmpty());assertEquals(before,f.adapter.values());assertEquals(0,f.saves);
        assertFalse(f.adapter.commit(Map.of("low",2d)).isEmpty());assertFalse(f.adapter.commit(Map.of("list",List.of("bad"))).isEmpty());
        assertEquals("",f.adapter.commit(Map.of("low",3,"high",6)));assertEquals(1,f.saves);
        assertEquals(3,f.adapter.values().get("low"));
    }
    @Test void persistenceFailureIsNotSuccessAndRestoresValues(){
        var f=new SettingsFixture("evileye_tweaks");f.fail=true;
        assertTrue(f.adapter.commit(Map.of("low",3)).contains("disk unavailable"));assertEquals(1,f.adapter.values().get("low"));
    }
}
