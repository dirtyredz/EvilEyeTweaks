package io.github.dirtyredz.evileyetweaks.config;
import java.util.Map;
/** Connection-scoped prediction projection, never persisted. Contains no client class references. */
public final class RemoteGameplaySettings {
    public record Values(double slowFall,boolean forceFuel,double ownerRadius,boolean sweep) {}
    private static volatile Values current;
    private RemoteGameplaySettings(){}
    public static Values get(){return current;}
    public static void clear(){current=null;}
    public static void accept(Map<String,Object> values){
        if(values.get("slowFall") instanceof Double slow&&Double.isFinite(slow)&&slow>=0&&slow<=1024
                &&values.get("fuel") instanceof Boolean fuel&&values.get("radius") instanceof Double radius
                &&Double.isFinite(radius)&&radius>=-1&&radius<=1024&&values.get("sweep") instanceof Boolean sweep)
            current=new Values(slow,fuel,radius,sweep);
    }
    public static Map<String,Object> local(){
        return Map.of("slowFall",TweaksConfig.movement().slowFallingMinDrop(),"fuel",TweaksConfig.furnace().forceFuelRouting(),
            "radius",TweaksConfig.pets().ownerNearbyRadius(),"sweep",TweaksConfig.pets().sweepSparesPets());
    }
}

