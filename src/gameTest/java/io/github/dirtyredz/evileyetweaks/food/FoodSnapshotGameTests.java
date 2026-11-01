package io.github.dirtyredz.evileyetweaks.food;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.FoodSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/** A real player's food data published through the producer, captured instead of sent. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FoodSnapshotGameTests {
    private static final String BATCH = "evileye_tweaks_food";
    private static final List<Sent> SENT = Collections.synchronizedList(new ArrayList<>());

    private record Sent(ServerPlayer player, FoodSnapshot snapshot) {
    }

    private FoodSnapshotGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void capture(ServerLevel level) {
        SENT.clear();
        TweaksConfig.applyFood(FoodSettings.DEFAULT);
        FoodSnapshotProducer.captureForTests((player, snapshot) -> SENT.add(new Sent(player, snapshot)));
    }

    @AfterBatch(batch = BATCH)
    public static void release(ServerLevel level) {
        FoodSnapshotProducer.captureForTests(null);
        TweaksConfig.reload();
    }

    private static List<FoodSnapshot> sentTo(ServerPlayer player) {
        synchronized (SENT) {
            return SENT.stream().filter(s -> s.player() == player).map(Sent::snapshot).toList();
        }
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void changesAreSentOnceEach(GameTestHelper helper) {
        ServerPlayer player = player(helper, "food_changes");
        player.getFoodData().setSaturation(3.5F);
        player.getFoodData().setExhaustion(1.0F);
        FoodSnapshotProducer.publishIfChanged(player);
        FoodSnapshotProducer.publishIfChanged(player);
        check(sentTo(player).size() == 1, "an unchanged player must not be resent, got " + sentTo(player).size());
        FoodSnapshot first = sentTo(player).get(0);
        check(first.saturation() == 3.5F && first.exhaustion() == 1.0F, "the real values are sent: " + first);

        player.getFoodData().setExhaustion(1.004F);
        FoodSnapshotProducer.publishIfChanged(player);
        check(sentTo(player).size() == 1, "an invisible exhaustion step is not resent");

        player.getFoodData().addExhaustion(0.5F);
        FoodSnapshotProducer.publishIfChanged(player);
        check(sentTo(player).size() == 2, "a visible exhaustion change is sent");

        player.getFoodData().setSaturation(2.0F);
        FoodSnapshotProducer.publishIfChanged(player);
        List<FoodSnapshot> all = sentTo(player);
        check(all.size() == 3 && all.get(2).saturation() == 2.0F, "a saturation change is sent");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void eatingUpdatesTheSnapshot(GameTestHelper helper) {
        ServerPlayer player = player(helper, "food_eat");
        player.getFoodData().setFoodLevel(10);
        player.getFoodData().setSaturation(0F);
        FoodSnapshotProducer.publishIfChanged(player);
        player.getFoodData().eat(6, 7.2F);
        FoodSnapshotProducer.publishIfChanged(player);
        List<FoodSnapshot> all = sentTo(player);
        check(all.size() == 2, "eating must produce a new snapshot, got " + all.size());
        check(all.get(1).saturation() == player.getFoodData().getSaturationLevel(), "the snapshot follows the food data");
        helper.succeed();
    }
}
