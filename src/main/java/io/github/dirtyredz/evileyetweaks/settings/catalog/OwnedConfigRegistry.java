package io.github.dirtyredz.evileyetweaks.settings.catalog;
import java.util.*;
public final class OwnedConfigRegistry {
    private final Map<String,SpecSettingsAdapter> providers=new LinkedHashMap<>();
    public boolean register(String sender,SpecSettingsAdapter provider) {
        if(!Set.of("evileye_tweaks","evileye_essentials").contains(sender)||!sender.equals(provider.id))return false;
        return providers.putIfAbsent(provider.id,provider)==null;
    }
    public SpecSettingsAdapter get(String id){return providers.get(id);}
    public Collection<SpecSettingsAdapter> providers(){return List.copyOf(providers.values());}
}

