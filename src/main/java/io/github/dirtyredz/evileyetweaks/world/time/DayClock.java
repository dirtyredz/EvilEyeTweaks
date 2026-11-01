package io.github.dirtyredz.evileyetweaks.world.time;

import io.github.dirtyredz.evileyetweaks.config.TimeSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Runs the Overworld clock at the configured day and night speeds through NeoForge's own day-time rate
 * ({@link ServerLevel#setDayTimePerTick}), which NeoForge persists in level.dat and syncs to clients so
 * they advance at the same rate. The rate only changes at dusk and dawn (and for the one tick that
 * crosses them), so there is no per-tick packet and no entity or block work. Other dimensions follow the
 * Overworld clock as in vanilla.
 */
public final class DayClock {
    /** NeoForge's "no rate set" value: vanilla, one day-time tick per game tick. */
    private static final float VANILLA_RATE = -1f;
    /** NeoForge ignores a zero rate; this stands in for a stopped clock. */
    private static final float STOPPED_RATE = 1.0e-6f;

    private DayClock() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LevelTickEvent.Pre.class, DayClock::onLevelTick);
    }

    private static void onLevelTick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            tick(level, TweaksConfig.time());
        }
    }

    /** One Overworld tick: pick this tick's rate, then pace the weather while someone sleeps. */
    public static void tick(ServerLevel level, TimeSettings settings) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) || level.tickRateManager().isFrozen()) {
            return;
        }
        if (settings.isVanilla()) {
            if (level.getDayTimePerTick() >= 0) {
                level.setDayTimePerTick(VANILLA_RATE);
            }
            return;
        }
        double timeOfDay = DaySpeedPolicy.timeOfDay(level.getDayTime() + (double) Math.max(0f, level.getDayTimeFraction()));
        double step = DaySpeedPolicy.step(timeOfDay, settings.daySpeed(), settings.nightSpeed());
        float rate = step <= 0 ? STOPPED_RATE : (float) step;
        if (rate != level.getDayTimePerTick()) {
            level.setDayTimePerTick(rate);
        }
        paceWeather(level, settings.weatherEffect(), step);
    }

    /**
     * Rain and thunder follow the time speed (Hourglass's weather effect): vanilla takes one tick off each
     * timer per game tick, so this takes off the remaining {@code floor(step) - 1}; a step below one tick
     * therefore holds the timers. Clear weather is not touched.
     */
    private static void paceWeather(ServerLevel level, TimeSettings.WeatherEffect effect, double step) {
        if (effect == TimeSettings.WeatherEffect.NEVER || !level.dimensionType().hasSkyLight()
                || !level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)
                || !(level.getLevelData() instanceof ServerLevelData data) || data.getClearWeatherTime() > 0) {
            return;
        }
        if (effect == TimeSettings.WeatherEffect.SLEEPING && level.players().stream().noneMatch(Player::isSleeping)) {
            return;
        }
        int extra = (int) Math.floor(step) - 1;
        if (extra == 0) {
            return;
        }
        if (data.getThunderTime() > 0) {
            data.setThunderTime(Math.max(1, data.getThunderTime() - extra));
        }
        if (data.getRainTime() > 0) {
            data.setRainTime(Math.max(1, data.getRainTime() - extra));
        }
    }
}
