package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The fill state for a crafting table opened the way the game opens it: by using the placed block (which runs the real
 * {@code openMenu}: id counter, open packet, container Open event), never by constructing the menu and assigning it.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeFillOpenPathGameTests {
    private static Opened open(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        var state = helper.getLevel().getBlockState(abs);
        InteractionResult result = state.useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        check(result.consumesAction(), "using a crafting table opens its menu");
        check(player.containerMenu instanceof CraftingMenu, "the opened menu is a crafting menu, got " + player.containerMenu.getClass());
        return new Opened(player.containerMenu.containerId);
    }

    private record Opened(int id) {
    }

    @GameTest(template = EMPTY)
    public static void stateIsPublishedForATableOpenedThroughTheBlock(GameTestHelper helper) {
        // A real ServerPlayer: NeoForge's FakePlayer overrides openMenu to do nothing, which is why the other recipe fill tests
        // construct menus and assign them directly and never exercise the open path.
        ServerPlayer player = io.github.dirtyredz.evileyetweaks.GameTestFixtures.mockPlayer(helper);
        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 0));
        player.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        player.getInventory().clearContent();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CRAFTING_TABLE);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 8));

        // Before the table: the inventory menu publishes.
        check(RecipeFillSessions.publish(player, false) != 0, "the inventory menu publishes");

        for (int round = 1; round <= 3; round++) {
            int id = open(helper, player, pos).id();
            check(CraftingMenuAccess.of(player) != null, "round " + round + ": the table's grid is recognised");
            check(player.containerMenu.stillValid(player), "round " + round + ": the table is still valid for the player");
            long token = RecipeFillSessions.publish(player, false);
            check(token != 0, "round " + round + ": a state is published for the opened table (container " + id + ")");
            RecipeFillStatePayload payload = RecipeFillSessions.currentPayload(player);
            check(payload.container() == id, "round " + round + ": the state names the open table's id " + id + ", not " + payload.container());
            check(RecipeFillService.execute(player, id, token, RecipeFillFixtures.CRAFTING_TABLE, 1) == RecipeFillOutcome.FILLED,
                    "round " + round + ": the published token fills on that table");
            player.closeContainer();
            check(player.containerMenu == player.inventoryMenu, "round " + round + ": closing returns to the inventory menu");
            check(RecipeFillSessions.publish(player, false) != 0, "round " + round + ": the inventory menu publishes again");
            player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 8));
        }
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
