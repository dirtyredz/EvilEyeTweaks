package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A player's hand interaction with a block. Syncs only when the real interaction changed {@code OPEN},
 * so cancelled or failed clicks and iron doors change nothing. Crouching opens just the one block.
 */
public final class ManualDoorHandler {
    private ManualDoorHandler() {
    }

    /**
     * @param before the state that handled the interaction (block states are immutable, so this is the
     *               state as it was before the click)
     */
    public static void afterUse(BlockState before, Level level, @Nullable Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !before.hasProperty(BlockStateProperties.OPEN)) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState after = level.getBlockState(pos);
        if (!after.hasProperty(BlockStateProperties.OPEN)
                || after.getValue(BlockStateProperties.OPEN) == before.getValue(BlockStateProperties.OPEN)) {
            return;
        }
        if (player != null && player.isCrouching()) {
            return;
        }
        if (!DoorClassifier.canOpenByHand(after)) {
            return;
        }
        DoorPropagationService.propagate(server, pos, after.getValue(BlockStateProperties.OPEN), player);
    }
}
