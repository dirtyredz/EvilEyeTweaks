package io.github.dirtyredz.evileyetweaks.config;
import net.minecraft.world.level.Level;
public final class EffectiveTweaksSettings {
    private EffectiveTweaksSettings(){}
    public static RemoteGameplaySettings.Values select(boolean client,RemoteGameplaySettings.Values local){
        var remote=RemoteGameplaySettings.get();return client&&remote!=null?remote:local;
    }
    private static RemoteGameplaySettings.Values values(Level level){
        return select(level.isClientSide(),new RemoteGameplaySettings.Values(TweaksConfig.movement().slowFallingMinDrop(),
            TweaksConfig.furnace().forceFuelRouting(),TweaksConfig.pets().ownerNearbyRadius(),TweaksConfig.pets().sweepSparesPets()));
    }
    public static double slowFall(Level level){return values(level).slowFall();}
    public static boolean forceFuel(Level level){return values(level).forceFuel();}
    public static double ownerRadius(Level level){return values(level).ownerRadius();}
    public static boolean sweep(Level level){return values(level).sweep();}
}

