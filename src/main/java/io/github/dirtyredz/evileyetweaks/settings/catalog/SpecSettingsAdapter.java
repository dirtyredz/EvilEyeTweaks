package io.github.dirtyredz.evileyetweaks.settings.catalog;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;
import java.util.function.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Server-safe projection of a registered spec, never a client-selected file. */
public final class SpecSettingsAdapter {
    public final String id;
    private final ModConfigSpec spec;
    private final Runnable save;
    private final Map<String, ModConfigSpec.ConfigValue<?>> leaves = new LinkedHashMap<>();
    private final Function<Map<String,Object>, String> crossValidate;
    private final Function<String,String> activation;
    private final Supplier<Map<String,Object>> captured;
    private Map<String,Object> observed = Map.of();
    private long revision;
    private boolean persistenceUncertain;
    private boolean registeredFile;
    private Runnable recoveryPublisher=()->{};
    public SpecSettingsAdapter onReconcile(Runnable publisher){recoveryPublisher=publisher;return this;}
    public SpecSettingsAdapter(String id, ModConfigSpec spec, Function<Map<String,Object>,String> crossValidate,
            Function<String,String> activation, Supplier<Map<String,Object>> captured) {
        this(id, spec, crossValidate, activation, captured, spec::save);
        registeredFile=true;
    }
    SpecSettingsAdapter(String id, ModConfigSpec spec, Function<Map<String,Object>,String> crossValidate,
            Function<String,String> activation, Supplier<Map<String,Object>> captured, Runnable save) {
        this.id=id; this.spec=spec; this.crossValidate=crossValidate; this.activation=activation; this.captured=captured; this.save=save;
        visit(spec.getValues());
    }
    private void visit(UnmodifiableConfig node) {
        for(Object value:node.valueMap().values()) {
            if(value instanceof ModConfigSpec.ConfigValue<?> leaf) {
                String path=String.join(".",leaf.getPath());
                if(leaves.putIfAbsent(path,leaf)!=null) throw new IllegalArgumentException("Duplicate path");
            } else if(value instanceof UnmodifiableConfig child) visit(child);
        }
        if(leaves.size()>4096) throw new IllegalArgumentException("Unsupported size: more than 4096 settings");
    }
    public static Object portable(Object value) {
        return value instanceof Enum<?> e ? e.name() : value instanceof List<?> list ? List.copyOf(list) : value;
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    private Object nativeValue(String path,Object value) {
        Object def=leaves.get(path).getDefault();
        return def instanceof Enum<?> e && value instanceof String s ? Enum.valueOf(e.getDeclaringClass(),s):value;
    }
    public Map<String,Object> values() {
        Map<String,Object> result=new LinkedHashMap<>();
        leaves.forEach((path,value)->result.put(path,portable(spec.isLoaded()?value.getRaw():value.getDefault())));
        return Map.copyOf(result);
    }
    public long revision() {
        Map<String,Object> now=values();
        if(!now.equals(observed)){observed=now;revision++;}
        return revision;
    }
    public Map<String,Object> schema() {
        Map<String,Object> schema=new LinkedHashMap<>();
        leaves.forEach((path,value)->{
            var rule=value.getSpec(); Object def=value.getDefault();
            Map<String,Object> entry=new LinkedHashMap<>();
            entry.put("default",portable(def));
            entry.put("translation",rule.getTranslationKey()==null?"":rule.getTranslationKey());
            entry.put("type",def instanceof Boolean?"boolean":def instanceof Integer?"integer":def instanceof Long?"long"
                    :def instanceof Number?"double":def instanceof Enum<?>?"enum":def instanceof List<?>?"list":"string");
            String label=path.substring(path.lastIndexOf('.')+1).replaceAll("([a-z0-9])([A-Z])","$1 $2");
            entry.put("label",SettingsMetadata.get(id,path,"label",Character.toUpperCase(label.charAt(0))+label.substring(1)));
            StringBuilder description=new StringBuilder();
            for(int i=1;i<value.getPath().size();i++){
                String comment=spec.getLevelComment(value.getPath().subList(0,i));
                if(comment!=null)description.append(comment).append("\n");
            }
            if(rule.getComment()!=null)description.append(rule.getComment());
            String authored=SettingsMetadata.get(id,path,"description","");
            if(!authored.isEmpty())description.append("\n").append(authored);
            String unit=SettingsMetadata.get(id,path,"unit","");
            if(!unit.isEmpty())description.append("\nUnit: ").append(unit);
            entry.put("description",description.toString());
            var range=rule.getRange();
            if(range!=null&&range.getMin() instanceof Number min&&range.getMax() instanceof Number max){
                entry.put("min",min.doubleValue());entry.put("max",max.doubleValue());
            }
            List<String> choices=new ArrayList<>();
            if(def instanceof Enum<?> e)for(Object option:e.getDeclaringClass().getEnumConstants())
                if(rule.test(option))choices.add(((Enum<?>)option).name());
            entry.put("choices",List.copyOf(choices));
            if(rule instanceof ModConfigSpec.ListValueSpec list && list.getSizeRange()!=null){
                entry.put("listMin",list.getSizeRange().getMin());entry.put("listMax",Math.min(1024,list.getSizeRange().getMax()));
            }
            entry.put("activation",SettingsMetadata.get(id,path,"activation",rule.restartType()==ModConfigSpec.RestartType.NONE?activation.apply(path):"Needs process restart"));
            schema.put(path,entry);
        });
        return schema;
    }
    public String fingerprint() {
        try {
            byte[] bytes=io.github.dirtyredz.evileyetweaks.settings.network.SettingsWireFormat.encode(schema());
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
    }
    public Map<String,Object> snapshot(boolean editable) {
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("id",id);out.put("file",id+"-common.toml");out.put("schema",schema());out.put("fingerprint",fingerprint());
        out.put("revision",revision());out.put("values",values());
        Map<String,Object> effective=new LinkedHashMap<>();
        leaves.forEach((path,value)->effective.put(path,portable(spec.isLoaded()?value.get():value.getDefault())));
        effective.putAll(captured.get());out.put("effective",effective);
        out.put("editable",editable&&spec.isLoaded()&&!persistenceUncertain);
        out.put("reason",persistenceUncertain?"Stored state uncertain after disk failure; repair config and restart service":
            !spec.isLoaded()?"Config unavailable":editable?"":"Requires host ownership or operator level 2");
        return out;
    }
    public String validate(Map<String,Object> proposed) {
        if(!proposed.keySet().equals(leaves.keySet()))return "Unknown or missing setting";
        for(var entry:proposed.entrySet()) {
            var leaf=leaves.get(entry.getKey());Object def=leaf.getDefault(),value=entry.getValue();
            if(value==null)return "Missing value";
            boolean valid=def instanceof Enum<?>?value instanceof String
                    :def instanceof List<?>?value instanceof List<?>:def.getClass().isInstance(value);
            if(!valid)return "Wrong type: "+entry.getKey();
            if(value instanceof Number n&&!Double.isFinite(n.doubleValue()))return "Non-finite number";
            if(value instanceof String s&&s.getBytes(StandardCharsets.UTF_8).length>4096)return "String too long";
            if(value instanceof List<?> list&&(list.size()>1024||list.stream().anyMatch(v->!(v instanceof String s)
                    ||s.getBytes(StandardCharsets.UTF_8).length>4096)))return "Invalid list";
            try {
                if(leaf.getSpec() instanceof ModConfigSpec.ListValueSpec listRule && value instanceof List<?> list
                        && listRule.getSizeRange()!=null && !listRule.getSizeRange().test(list.size()))return "Invalid list size: "+entry.getKey();
                if(!leaf.getSpec().test(nativeValue(entry.getKey(),value)))return "Invalid value: "+entry.getKey();
            }
            catch(RuntimeException ex){return "Invalid value: "+entry.getKey();}
        }
        return crossValidate.apply(Map.copyOf(proposed));
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private void set(String path,Object value){((ModConfigSpec.ConfigValue)leaves.get(path)).set(nativeValue(path,value));}
    public String commit(Map<String,Object> patch) {
        if(!spec.isLoaded()||persistenceUncertain)return "Config unavailable or stored state uncertain";
        Map<String,Object> before=values(),proposed=new LinkedHashMap<>(before);
        proposed.putAll(patch);
        String error=validate(proposed);if(!error.isEmpty())return error;
        if(proposed.equals(before))return "";
        try {patch.forEach(this::set);save.run();return "";}
        catch(RuntimeException ex){
            patch.keySet().forEach(path->set(path,before.get(path)));
            try {save.run();}catch(RuntimeException rollback){ex.addSuppressed(rollback);reconcileDisk();}
            return "Persistence failure: "+ex.getMessage();
        }
    }
    private void reconcileDisk(){
        persistenceUncertain=true;
        if(!registeredFile)return;
        try{
            var path=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve(id+"-common.toml");
            if(!java.nio.file.Files.isRegularFile(path))return;
            try(var disk=com.electronwill.nightconfig.core.file.CommentedFileConfig.of(path)){
                disk.load();Map<String,Object> actual=new LinkedHashMap<>();
                leaves.forEach((key,value)->actual.put(key,portable(read(value,disk))));
                if(!validate(actual).isEmpty())return;
                actual.forEach(this::set);spec.afterReload();recoveryPublisher.run();persistenceUncertain=false;
            }
        }catch(RuntimeException ignored){/* Never acknowledge uncertain persistence as success. */}
    }
    private static <T> T read(ModConfigSpec.ConfigValue<T> value,com.electronwill.nightconfig.core.Config data){
        return value.getRaw(data,value.getPath(),value::getDefault);
    }
}
