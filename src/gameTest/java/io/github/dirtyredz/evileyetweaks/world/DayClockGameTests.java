package io.github.dirtyredz.evileyetweaks.world;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.TimeSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The real Overworld clock with the daylight cycle on. The clock is global, so each case is alone in its
 * batch; the cycle is switched off again and NeoForge's rate reset afterwards.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DayClockGameTests {
    private static final String DAY = "evileye_tweaks_time_day";
    private static final String NIGHT = "evileye_tweaks_time_night";
    private static final String DUSK = "evileye_tweaks_time_dusk";
    private static final int TICKS = 40;

    private DayClockGameTests() {
    }

    private static void start(ServerLevel level) {
        TweaksConfig.applyTime(TimeSettings.DEFAULT);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, level.getServer());
    }

    private static void stop(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.setDayTimePerTick(-1f);
        TweaksConfig.reload();
    }

    @BeforeBatch(batch = DAY)
    public static void startDay(ServerLevel level) {
        start(level);
    }

    @AfterBatch(batch = DAY)
    public static void stopDay(ServerLevel level) {
        stop(level);
    }

    @BeforeBatch(batch = NIGHT)
    public static void startNight(ServerLevel level) {
        start(level);
    }

    @AfterBatch(batch = NIGHT)
    public static void stopNight(ServerLevel level) {
        stop(level);
    }

    @BeforeBatch(batch = DUSK)
    public static void startDusk(ServerLevel level) {
        start(level);
    }

    @AfterBatch(batch = DUSK)
    public static void stopDusk(ServerLevel level) {
        stop(level);
    }

    /** Sets the clock, waits {@link #TICKS} ticks and checks how far it moved (one tick of slack). */
    private static void expectAdvance(GameTestHelper helper, long from, long expected, String what) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(from);
        helper.runAfterDelay(TICKS, () -> {
            long moved = level.getDayTime() - from;
            check(Math.abs(moved - expected) <= 1, what + ": expected about " + expected + " in " + TICKS + " ticks, got " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = DAY)
    public static void dayRunsAtHalfSpeed(GameTestHelper helper) {
        expectAdvance(helper, 1000, TICKS / 2, "day");
    }

    @GameTest(template = EMPTY, batch = NIGHT)
    public static void nightRunsAtVanillaSpeed(GameTestHelper helper) {
        expectAdvance(helper, 13000, TICKS, "night");
    }

    @GameTest(template = EMPTY, batch = DUSK)
    public static void duskSwitchesSpeedOnTheBoundary(GameTestHelper helper) {
        // 10 day ticks take 20 game ticks at half speed, the other 20 game ticks run at night speed.
        expectAdvance(helper, 12490, 30, "across dusk");
    }
}
