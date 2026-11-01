package io.github.dirtyredz.evileyetweaks.world.trees;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Function;

/**
 * Block facts for felling: logs are {@code #minecraft:logs} minus stripped variants (by registry path),
 * warts are {@code #minecraft:wart_blocks} and shroomlight, roots are mangrove roots, leaves are
 * {@code #minecraft:leaves}. Unloaded positions read as {@link TreePart#OTHER}, so a scan never loads chunks.
 */
public final class TreeBlocks {
    private TreeBlocks() {
    }

    public static boolean isLog(BlockState state) {
        return state.is(BlockTags.LOGS) && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("stripped");
    }

    /** Classifier for a scan started from a log of {@code logBlock}. */
    public static Function<BlockPos, TreePart> classifier(Level level, Block logBlock, boolean allowMixedLogs) {
        return pos -> level.isLoaded(pos) ? classify(level.getBlockState(pos), logBlock, allowMixedLogs) : TreePart.OTHER;
    }

    static TreePart classify(BlockState state, Block logBlock, boolean allowMixedLogs) {
        if (isLog(state)) {
            return allowMixedLogs || state.is(logBlock) ? TreePart.LOG : TreePart.OTHER;
        }
        if (state.is(BlockTags.WART_BLOCKS) || state.is(Blocks.SHROOMLIGHT)) {
            return TreePart.WART;
        }
        if (state.is(Blocks.MANGROVE_ROOTS)) {
            return TreePart.ROOTS;
        }
        if (state.is(BlockTags.LEAVES)) {
            return state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT)
                    ? TreePart.PERSISTENT_LEAF : TreePart.LEAF;
        }
        return TreePart.OTHER;
    }
}
