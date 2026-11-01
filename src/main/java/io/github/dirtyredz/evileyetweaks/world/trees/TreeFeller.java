package io.github.dirtyredz.evileyetweaks.world.trees;

import io.github.dirtyredz.evileyetweaks.config.TreeSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;

/**
 * Fells the whole tree when a player breaks one of its logs with an axe (FallingTree's instantaneous
 * mode). The broken log itself is left to vanilla (its drops, stats and one point of wear); every other
 * block is broken here, furthest first, each through its own break event so protection mods can refuse
 * it, with the player's tool for loot. Tool wear is one point per log in total, and never more logs than
 * the tool has durability left. One scan per break.
 */
public final class TreeFeller {
    /** Players with this tag never fell trees ({@code /treefelling toggle}); FallingTree's tag, kept as is. */
    public static final String DISABLED_TAG = "fallingtree-disabled";

    private static boolean felling;

    private TreeFeller() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, TreeFeller::onBreak);
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (felling || event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        fell(level, player, event.getPos(), event.getState(), TweaksConfig.trees());
    }

    /** Whether this player, as they are now, fells trees. */
    public static boolean canFell(ServerPlayer player, TreeSettings settings) {
        if (!settings.treeFelling() || (player.isCreative() && !settings.fellInCreative())
                || (settings.sneakDisables() && player.isCrouching()) || player.getTags().contains(DISABLED_TAG)) {
            return false;
        }
        ItemStack tool = player.getMainHandItem();
        return tool.getItem() instanceof AxeItem || tool.canPerformAction(ItemAbilities.AXE_DIG);
    }

    /** Fells the tree {@code origin} belongs to; returns how many blocks were broken besides {@code origin}. */
    public static int fell(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState state, TreeSettings settings) {
        if (!TreeBlocks.isLog(state) || !canFell(player, settings)) {
            return 0;
        }
        TreeScan.Result result = TreeScan.scan(origin,
                TreeBlocks.classifier(level, state.getBlock(), settings.allowMixedLogs()), settings);
        switch (result.status()) {
            case TOO_BIG_TO_SCAN -> {
                notify(player, "evileye_tweaks.trees.too_big_to_scan",
                        "This tree is too big to scan (more than %s blocks)", settings.maxScanSize());
                return 0;
            }
            case NOT_A_TREE -> {
                return 0;
            }
            default -> {
            }
        }
        if (result.parts().size() > settings.maxTreeSize()) {
            notify(player, "evileye_tweaks.trees.too_big_to_fell",
                    "This tree is too big to fell in one hit (more than %s blocks)", settings.maxTreeSize());
            return 0;
        }
        ItemStack tool = player.getMainHandItem();
        int limit = tool.isDamageableItem() ? Math.min(result.parts().size(), tool.getMaxDamage() - tool.getDamageValue())
                : result.parts().size();
        int broken = breakParts(level, player, tool, result.parts().subList(0, Math.max(0, limit)));
        if (broken > 1 && tool.isDamageableItem()) {
            tool.hurtAndBreak(broken - 1, player, EquipmentSlot.MAINHAND);
        }
        return broken;
    }

    private static int breakParts(ServerLevel level, ServerPlayer player, ItemStack tool, List<TreeScan.Found> parts) {
        int broken = 0;
        felling = true;
        try {
            for (TreeScan.Found part : parts) {
                BlockPos pos = part.pos();
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) {
                    continue;
                }
                player.awardStat(Stats.ITEM_USED.get(tool.getItem()));
                BlockEntity blockEntity = level.getBlockEntity(pos);
                state.getBlock().playerDestroy(level, player, pos, state, blockEntity, tool);
                level.removeBlock(pos, false);
                broken++;
            }
        } finally {
            felling = false;
        }
        return broken;
    }

    private static void notify(ServerPlayer player, String key, String fallback, int limit) {
        player.displayClientMessage(Component.translatableWithFallback(key, fallback, limit), true);
    }
}
