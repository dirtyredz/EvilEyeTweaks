package io.github.dirtyredz.evileyetweaks.integration.essentials;
import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;
import java.util.function.*;
public final class EssentialsSettingsProvider {
    private EssentialsSettingsProvider(){}
    @SuppressWarnings("unchecked")
    public static boolean accept(Object value,OwnedConfigRegistry registry){
        if (!(value instanceof Map<?,?> data) || !(data.get("spec") instanceof ModConfigSpec spec)
            || !(data.get("validate") instanceof Function<?,?> validate) || !(data.get("activation") instanceof Function<?,?> activation)
            || !(data.get("effective") instanceof Supplier<?> effective) || !(data.get("reconcile") instanceof Runnable reconcile)) return false;
        registry.register("evileye_essentials",new SpecSettingsAdapter("evileye_essentials",spec,
            (Function<Map<String,Object>,String>)validate,(Function<String,String>)activation,
            (Supplier<Map<String,Object>>)effective).onReconcile(reconcile));
        return true;
    }
}
