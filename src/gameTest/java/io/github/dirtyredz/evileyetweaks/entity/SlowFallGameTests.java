package io.github.dirtyredz.evileyetweaks.entity;

import com.mojang.authlib.GameProfile;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.MovementSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.plotFloor;

/**
 * Slow Falling threshold, driven through the real LivingEntity tick and travel on a player the test steers
 * itself (a server fake player is never simulated server-side, so it would not move). The shipped batch
 * runs the default 3-block threshold; the vanilla batch runs 0 and reproduces the original complaint
 * (floating down stairs).
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlowFallGameTests {
    private static final String SHIPPED = "evileye_tweaks_slowfall_shipped";
    private static final String VANILLA = "evileye_tweaks_slowfall_vanilla";

    private static double storedThreshold;
    private static io.github.dirtyredz.evileyetweaks.settings.catalog.SpecSettingsAdapter settingsAdapter() {
        return new io.github.dirtyredz.evileyetweaks.settings.catalog.SpecSettingsAdapter("evileye_tweaks", TweaksConfig.SPEC,
                values -> "", path -> "Live", java.util.Map::of);
    }
    @BeforeBatch(batch = "slowfall_settings_applied")
    public static void applyThroughSettings(ServerLevel level) {
        var adapter = settingsAdapter();
        storedThreshold = (Double) adapter.values().get("movement.slowFallingMinDrop");
        check(adapter.commit(java.util.Map.of("movement.slowFallingMinDrop", 0d)).isEmpty(), "settings save failed");
    }
    @AfterBatch(batch = "slowfall_settings_applied")
    public static void restoreApplied(ServerLevel level) {
        check(settingsAdapter().commit(java.util.Map.of("movement.slowFallingMinDrop", storedThreshold)).isEmpty(), "restore failed");
    }
    @GameTest(template = PLOT, batch = "slowfall_settings_applied", timeoutTicks = 200)
    public static void appliedThresholdChangesSimulatedMovement(GameTestHelper helper) {
        walkRamp(helper, longest -> check(longest >= 11, "applied zero threshold must float down stairs: " + longest));
    }

    private SlowFallGameTests() {
    }

    @BeforeBatch(batch = SHIPPED)
    public static void shipped(ServerLevel level) {
        TweaksConfig.applyMovement(MovementSettings.DEFAULT);
    }

    @BeforeBatch(batch = VANILLA)
    public static void vanilla(ServerLevel level) {
        TweaksConfig.applyMovement(new MovementSettings(0.0));
    }

    @AfterBatch(batch = SHIPPED)
    public static void restoreShipped(ServerLevel level) {
        TweaksConfig.reload();
    }

    @AfterBatch(batch = VANILLA)
    public static void restoreVanilla(ServerLevel level) {
        TweaksConfig.reload();
    }

    /** A player the test controls: it simulates its own movement as the local player of a client does. */
    private static final class SteeredPlayer extends Player {
        SteeredPlayer(ServerLevel level, Vec3 at) {
            super(level, BlockPos.containing(at), 0f, new GameProfile(UUID.randomUUID(), "eet_slowfall"));
            setPos(at);
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100000, 0, false, false));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public boolean isControlledByLocalInstance() {
            return true;
        }
    }

    private static SteeredPlayer playerAt(GameTestHelper helper, BlockPos relative) {
        BlockPos at = helper.absolutePos(relative);
        return new SteeredPlayer(helper.getLevel(), new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
    }

    /** Walks a four-step stair ramp south; hands the longest run of ticks spent off the ground to the verdict. */
    private static void walkRamp(GameTestHelper helper, IntConsumer verdict) {
        plotFloor(helper);
        // Stairs rise toward the north, so walking south goes down: tops at y = 4, 3, 2, 1.
        for (int i = 0; i < 4; i++) {
            helper.setBlock(new BlockPos(4, 4 - i, 1 + i), Blocks.OAK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.NORTH));
            for (int y = 1; y < 4 - i; y++) {
                helper.setBlock(new BlockPos(4, y, 1 + i), Blocks.STONE);
            }
        }
        for (int y = 1; y <= 4; y++) {
            helper.setBlock(new BlockPos(4, y, 0), Blocks.STONE);
        }
        SteeredPlayer player = playerAt(helper, new BlockPos(4, 5, 0));
        int[] airborne = {0, 0};
        helper.onEachTick(() -> {
            player.zza = 1.0f;
            player.tick();
            if (player.onGround()) {
                airborne[0] = 0;
            } else {
                airborne[0]++;
                airborne[1] = Math.max(airborne[1], airborne[0]);
            }
        });
        helper.runAfterDelay(90, () -> {
            check(player.getY() <= helper.absolutePos(new BlockPos(4, 1, 0)).getY() + 1.01,
                    "player never reached the bottom of the ramp, y=" + player.getY());
            verdict.accept(airborne[1]);
            helper.succeed();
        });
    }

    @GameTest(template = PLOT, batch = SHIPPED, timeoutTicks = 200)
    public static void walkingDownStairsIsNormal(GameTestHelper helper) {
        walkRamp(helper, longestAirTime -> check(longestAirTime <= 8,
                "stairs should drop at normal gravity, but the longest air time was " + longestAirTime + " ticks"));
    }

    @GameTest(template = PLOT, batch = VANILLA, timeoutTicks = 200)
    public static void withThresholdZeroStairsFloat(GameTestHelper helper) {
        walkRamp(helper, longestAirTime -> check(longestAirTime >= 11,
                "vanilla Slow Falling should float down stairs, but the longest air time was " + longestAirTime + " ticks"));
    }

    /**
     * Drops a player 8 blocks. calm collects (largest change in vertical speed, samples) while the fall is past
     * the threshold; fast collects (smallest change, samples) while it is still below it.
     */
    private static void drop(GameTestHelper helper, Consumer<SteeredPlayer> verdict, double[] calm, double[] fast) {
        plotFloor(helper);
        // GameTest closes the template with a barrier ceiling; open a shaft through it for the long fall.
        for (int y = 5; y <= 8; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.AIR);
        }
        SteeredPlayer player = playerAt(helper, new BlockPos(4, 9, 4));
        player.setHealth(20f);
        double[] previous = {0};
        helper.onEachTick(() -> {
            float fallenBefore = player.fallDistance;
            boolean airborne = !player.onGround();
            player.tick();
            double dv = Math.abs(player.getDeltaMovement().y - previous[0]);
            previous[0] = player.getDeltaMovement().y;
            if (airborne && !player.onGround()) {
                if (fallenBefore > 3.5f) {
                    calm[0] = Math.max(calm[0], dv);
                    calm[1]++;
                } else if (fallenBefore < 2.5f && fallenBefore > 0.5f) {
                    fast[0] = Math.min(fast[0], dv);
                    fast[1]++;
                }
            }
        });
        helper.runAfterDelay(80, () -> {
            verdict.accept(player);
            helper.succeed();
        });
    }

    @GameTest(template = PLOT, batch = SHIPPED, timeoutTicks = 200)
    public static void longDropEngagesSlowFallAndTakesNoDamage(GameTestHelper helper) {
        double[] calm = {0, 0};
        double[] fast = {Double.MAX_VALUE, 0};
        drop(helper, player -> {
            check(calm[1] >= 2, "the fall should pass the threshold while airborne, samples=" + calm[1]);
            check(fast[1] >= 2, "the first blocks of the fall should be sampled, samples=" + fast[1]);
            check(fast[0] > 0.05, "below the threshold gravity should be normal, smallest change in speed " + fast[0]);
            check(calm[0] < 0.03, "past the threshold gravity should be the slow-falling one, largest change in speed " + calm[0]);
            check(player.onGround(), "the player should have landed");
            check(player.getHealth() == 20f, "a drop with Slow Falling must not hurt, health " + player.getHealth());
        }, calm, fast);
    }
}
