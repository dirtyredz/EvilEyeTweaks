package io.github.dirtyredz.evileyetweaks.settings.catalog;
/** Authored presentation facts loaded without client resources or classes. */
public final class SettingsMetadata {
    private static final com.google.gson.JsonObject DATA=load();
    private SettingsMetadata(){}
    private static com.google.gson.JsonObject load(){
        try(var stream=SettingsMetadata.class.getResourceAsStream("/assets/evileye_tweaks/settings/metadata.json")){
            if(stream==null)return new com.google.gson.JsonObject();
            return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
    }
    public static String get(String provider,String path,String key,String fallback){
        if(!provider.equals("evileye_tweaks")||!DATA.has(path)||!DATA.getAsJsonObject(path).has(key))return fallback;
        return DATA.getAsJsonObject(path).get(key).getAsString();
    }
    public static java.util.Set<String> paths(){return DATA.keySet();}
}
