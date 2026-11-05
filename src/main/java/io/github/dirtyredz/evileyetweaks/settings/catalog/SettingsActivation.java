package io.github.dirtyredz.evileyetweaks.settings.catalog;

/** When a changed Tweaks setting takes effect, as shown in the settings catalog; a policy over config paths. */
public final class SettingsActivation {
    private SettingsActivation(){}
    public static String of(String path){
        if(path.startsWith("attributes."))return "Needs process restart on server and client; coordinate startup configs";
        if(path.startsWith("bedrock."))return "Server-only: newly generated terrain";
        if(path.startsWith("trees."))return "Server-only: new scheduling decisions; queued work may finish";
        return "Next applicable tick/event";
    }
}
