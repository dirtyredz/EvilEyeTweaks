package io.github.dirtyredz.evileyetweaks.world.trees;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /treefelling toggle}: any player switches whole-tree felling off or on for themselves (FallingTree's
 * {@code /fallingtree toggle}; the same player tag, so earlier choices carry over).
 */
public final class TreeFellingCommand {
    private TreeFellingCommand() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> register(event.getDispatcher()));
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("treefelling")
                .then(Commands.literal("toggle").executes(context -> toggle(context.getSource().getPlayerOrException()))));
    }

    static int toggle(ServerPlayer player) {
        boolean enabled = player.getTags().contains(TreeFeller.DISABLED_TAG);
        if (enabled) {
            player.removeTag(TreeFeller.DISABLED_TAG);
        } else {
            player.addTag(TreeFeller.DISABLED_TAG);
        }
        player.sendSystemMessage(enabled
                ? Component.translatableWithFallback("evileye_tweaks.trees.toggle.enabled", "Tree felling enabled")
                : Component.translatableWithFallback("evileye_tweaks.trees.toggle.disabled", "Tree felling disabled"));
        return 1;
    }
}
