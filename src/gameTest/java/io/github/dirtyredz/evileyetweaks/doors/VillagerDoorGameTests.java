package io.github.dirtyredz.evileyetweaks.doors;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicBoolean;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.PLOT;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.doublePair;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.floor;
import static io.github.dirtyredz.evileyetweaks.doors.DoorFixtures.open;

/**
 * A real villager walks through one door of a double door in a wall. Its own door AI opens and later
 * closes the door it uses; the other door must follow both times. Vanilla only closes a door when the
 * villager is still on its path a while after passing it (InteractWithDoor waits up to 20 ticks after
 * each node change and gives up beyond 3 blocks), so the walk continues six blocks past the wall at a
 * slow pace.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillagerDoorGameTests {
    private static final BlockPos LEFT = new BlockPos(4, 1, 2);
    private static final BlockPos RIGHT = new BlockPos(5, 1, 2);

    private VillagerDoorGameTests() {
    }

    @GameTest(template = PLOT, timeoutTicks = 600)
    public static void villagerOpensAndClosesBothDoors(GameTestHelper helper) {
        floor(helper);
        for (int x = 0; x < 9; x++) {
            if (x == LEFT.getX() || x == RIGHT.getX()) {
                continue;
            }
            helper.setBlock(new BlockPos(x, 1, LEFT.getZ()), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, LEFT.getZ()), Blocks.STONE);
        }
        doublePair(helper, LEFT, Blocks.OAK_DOOR);
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 0));
        BlockPos target = helper.absolutePos(new BlockPos(4, 1, 7));
        AtomicBoolean sawBothOpen = new AtomicBoolean();
        helper.onEachTick(() -> {
            villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.4F, 0));
            if (open(helper, LEFT) && open(helper, RIGHT)) {
                sawBothOpen.set(true);
            }
            check(open(helper, LEFT) == open(helper, RIGHT), "doors out of step while the villager passes");
        });
        helper.succeedWhen(() -> {
            check(sawBothOpen.get(), "the villager has not opened the doors yet");
            check(villager.blockPosition().getZ() > helper.absolutePos(LEFT).getZ() + 1, "the villager has not passed through");
            check(!open(helper, LEFT) && !open(helper, RIGHT), "both doors should close behind the villager (left open=" + open(helper, LEFT)
                    + ", right open=" + open(helper, RIGHT) + ", villager at " + helper.relativePos(villager.blockPosition())
                    + ", path=" + villager.getBrain().getMemory(MemoryModuleType.PATH).isPresent()
                    + ", doors to close=" + villager.getBrain().getMemory(MemoryModuleType.DOORS_TO_CLOSE) + ")");
        });
    }
}
