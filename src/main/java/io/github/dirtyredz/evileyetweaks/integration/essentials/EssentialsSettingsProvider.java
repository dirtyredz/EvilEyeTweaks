package io.github.dirtyredz.evileyetweaks.integration.essentials;
import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;
import java.util.function.*;
public final class EssentialsSettingsProvider {
    private EssentialsSettingsProvider(){}
    @SuppressWarnings("unchecked")
    public static void process(InterModProcessEvent event,OwnedConfigRegistry registry){
        event.getIMCStream().filter(m->m.senderModId().equals("evileye_essentials")&&m.method().equals("settings_provider_v1"))
            .forEach(m->{
                if(m.messageSupplier().get() instanceof Map<?,?> data&&data.get("spec") instanceof ModConfigSpec spec
                    &&data.get("validate") instanceof Function<?,?> validate&&data.get("activation") instanceof Function<?,?> activation
                    &&data.get("effective") instanceof Supplier<?> effective&&data.get("reconcile") instanceof Runnable reconcile)
                    registry.register(m.senderModId(),new SpecSettingsAdapter(m.senderModId(),spec,
                        (Function<Map<String,Object>,String>)validate,(Function<String,String>)activation,
                        (Supplier<Map<String,Object>>)effective).onReconcile(reconcile));
            });
    }
}
