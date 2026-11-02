package io.github.dirtyredz.evileyetweaks.settings.catalog;
import com.electronwill.nightconfig.core.CommentedConfig;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;
public final class SettingsFixture {
    public final ModConfigSpec spec;
    public final SpecSettingsAdapter adapter;
    public int saves;
    public boolean fail;
    public SettingsFixture(String id){
        var b=new ModConfigSpec.Builder();b.defineInRange("low",1,0,10);b.defineInRange("high",9,0,10);
        b.defineListAllowEmpty("list",List.of(),()->"ok",v->v instanceof String s&&s.startsWith("ok"));
        spec=b.build();var config=CommentedConfig.inMemory();spec.correct(config);spec.acceptConfig(io.github.dirtyredz.evileyetweaks.settings.TestConfigs.loaded(config));
        adapter=new SpecSettingsAdapter(id,spec,v->(Integer)v.get("low")<=(Integer)v.get("high")?"":"low exceeds high",
            path->"Live",Map::of,()->{if(fail)throw new IllegalStateException("disk unavailable");saves++;spec.afterReload();});
    }
}

