package io.github.dirtyredz.evileyetweaks;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Shared GameTest setup: clean fake players, assertions and item multisets. */
public final class GameTestFixtures {
    /** 4x3x4 empty template. */
    public static final String EMPTY = "empty";
    /** 9x5x9 empty template for door layouts. */
    public static final String PLOT = "plot";

    private GameTestFixtures() {
    }

    /** Stone floor at y = 0 across the whole 9x9 plot. */
    public static void plotFloor(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** A clean fake server player standing in the plot with an empty inventory and its own menu open. */
    public static ServerPlayer player(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        UUID id = UUID.nameUUIDFromBytes(("evileye_tweaks:" + name).getBytes(StandardCharsets.UTF_8));
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(id, "eet_" + name));
        player.getInventory().clearContent();
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        player.containerMenu = player.inventoryMenu;
        player.setShiftKeyDown(false);
        player.setPose(net.minecraft.world.entity.Pose.STANDING);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
        player.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        return player;
    }

    /**
     * Every stack in the menu (its own slots plus the player inventory it shows) and the carried stack,
     * keyed by item and component patch, so a transfer can be checked for exact conservation.
     */
    public static Map<String, Integer> multiset(AbstractContainerMenu menu) {
        Map<String, Integer> counts = new TreeMap<>();
        for (int i = 0; i < menu.slots.size(); i++) {
            add(counts, menu.getSlot(i).getItem());
        }
        add(counts, menu.getCarried());
        return counts;
    }

    private static void add(Map<String, Integer> counts, ItemStack stack) {
        if (!stack.isEmpty()) {
            counts.merge(stack.getItem() + stack.getComponentsPatch().toString(), stack.getCount(), Integer::sum);
        }
    }
}
