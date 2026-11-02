package io.github.dirtyredz.evileyetweaks.inventory.refill;

import com.mojang.authlib.GameProfile;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AutoRefillGameTests {
    private AutoRefillGameTests() { }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = GameTestFixtures.player(helper, "refill_" + name);
        player.getInventory().selected = 0;
        AutoRefill.preferences(player, true, false);
        return player;
    }

    /** Exposes the vanilla completion seam, so tests execute actual food/result handling and NeoForge events. */
    private static final class UsePlayer extends FakePlayer {
        UsePlayer(ServerLevel level) { super(level, new GameProfile(UUID.randomUUID(), "refill_use")); }
        void finish() { completeUsingItem(); }
    }

    @GameTest(template = EMPTY)
    public static void actualFoodConsumptionRefillsBothHandsAfterCompletion(GameTestHelper helper) {
        for (InteractionHand hand : InteractionHand.values()) {
            UsePlayer player = new UsePlayer(helper.getLevel());
            AutoRefill.preferences(player, true, false);
            player.setItemInHand(hand, new ItemStack(Items.APPLE));
            player.getInventory().setItem(9, new ItemStack(Items.APPLE, 7));
            player.getInventory().setItem(10, new ItemStack(Items.APPLE, 24));
            player.startUsingItem(hand);
            player.finish();
            check(player.getItemInHand(hand).isEmpty(), "native completion consumed the apple; event did not write inline");
            AutoRefill.tick(player);
            check(player.getItemInHand(hand).getCount() == 24, "largest exact spare refills " + hand);
            check(player.getInventory().getItem(10).isEmpty(), "source removed");
            check(player.getInventory().getItem(9).getCount() == 7, "smaller source untouched");
            check(total(player, Items.APPLE) == 31, "one consumed, all remaining apples conserved");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void actualPlacementRefillsOnlyAfterNativeOperation(GameTestHelper helper) {
        ServerPlayer player = player(helper, "place");
        BlockPos floor = helper.absolutePos(new BlockPos(1, 0, 1));
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
        player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 17));
        var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, .5, 0), Direction.UP, floor, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        check(helper.getLevel().getBlockState(floor.above()).is(Blocks.COBBLESTONE), "real block placed");
        check(player.getMainHandItem().isEmpty(), "native operation completes before refill");
        AutoRefill.tick(player);
        check(player.getMainHandItem().getCount() == 17, "placement provenance refills");
        check(total(player, Items.COBBLESTONE) == 17, "placed item consumed exactly once");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sameKindToolSwapPreservesWornToolAndAllComponents(GameTestHelper helper) {
        ServerPlayer player = player(helper, "tool");
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(worn.getMaxDamage() - 10);
        worn.set(DataComponents.CUSTOM_NAME, Component.literal("Keep me"));
        player.setItemInHand(InteractionHand.OFF_HAND, worn);
        ItemStack spare = new ItemStack(Items.DIAMOND_PICKAXE);
        player.getInventory().setItem(9, new ItemStack(Items.STONE_PICKAXE));
        player.getInventory().setItem(10, spare);
        var before = GameTestFixtures.multiset(player.inventoryMenu);
        AutoRefill.tick(player);
        check(player.getOffhandItem() == spare, "best same-kind tier goes to offhand");
        check(player.getInventory().getItem(10) == worn, "worn object retained at spare's old index");
        check(GameTestFixtures.multiset(player.inventoryMenu).equals(before), "full component/count multiset conserved");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void identicalToolWinsBeforeHigherTierAndFullInventoryStillSwaps(GameTestHelper helper) {
        ServerPlayer player = player(helper, "exact");
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        ItemStack worn = new ItemStack(Items.IRON_AXE);
        worn.setDamageValue(worn.getMaxDamage() - 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, worn);
        player.getInventory().setItem(9, new ItemStack(Items.NETHERITE_AXE));
        player.getInventory().setItem(10, new ItemStack(Items.IRON_AXE));
        var before = GameTestFixtures.multiset(player.inventoryMenu);
        AutoRefill.tick(player);
        check(player.getMainHandItem().is(Items.IRON_AXE) && player.getMainHandItem().getDamageValue() == 0, "identical first");
        check(GameTestFixtures.multiset(player.inventoryMenu).equals(before), "full inventory swap conserves everything");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bowlsAndManualRemovalNeverRefill(GameTestHelper helper) {
        UsePlayer player = new UsePlayer(helper.getLevel());
        AutoRefill.preferences(player, true, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSHROOM_STEW));
        player.getInventory().setItem(9, new ItemStack(Items.MUSHROOM_STEW));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        player.finish();
        AutoRefill.tick(player);
        check(player.getMainHandItem().is(Items.BOWL), "native bowl retained");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "manual empty slot has no provenance");
        check(player.getInventory().getItem(9).is(Items.MUSHROOM_STEW), "spare untouched");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void staleSelectionSuspensionAndChestMenuRejectRefill(GameTestHelper helper) {
        ServerPlayer player = player(helper, "stale");
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 5));
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND));
        player.getInventory().selected = 1;
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "changed selected slot rejects intent");
        AutoRefill.preferences(player, true, true);
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.OFF_HAND));
        AutoRefill.preferences(player, true, false);
        AutoRefill.tick(player);
        check(player.getOffhandItem().isEmpty(), "GUI suspension discards intent");
        player.containerMenu = new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x3, 9,
                player.getInventory(), new SimpleContainer(27), 3);
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND));
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "open live chest rejects refill");
        player.containerMenu = player.inventoryMenu;
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "closing never revives discarded intent");
        check(total(player, Items.STONE) == 5, "rejections leave supplies intact");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nullHandAndUnnegotiatedPlayersDoNothing(GameTestHelper helper) {
        ServerPlayer player = GameTestFixtures.player(helper, "refill_no_optin");
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 5));
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND));
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "no opt-in, no action");
        AutoRefill.preferences(player, true, false);
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), null));
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "crafting's null hand rejected");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void exactComponentsAndLoyaltyAreRespected(GameTestHelper helper) {
        ServerPlayer player = player(helper, "components");
        ItemStack named = new ItemStack(Items.STONE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 64));
        player.getInventory().setItem(10, named.copyWithCount(8));
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, named, InteractionHand.OFF_HAND));
        AutoRefill.tick(player);
        check(player.getOffhandItem().getCount() == 8 && player.getOffhandItem().getHoverName().getString().equals("Named"),
                "full components match before stack-size preference");
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.setDamageValue(trident.getMaxDamage() - 5);
        trident.enchant(helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.LOYALTY), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, trident);
        player.getInventory().setItem(11, new ItemStack(Items.TRIDENT));
        AutoRefill.tick(player);
        check(player.getMainHandItem() == trident, "loyalty held tool is never swapped");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void closeAndLogoutDiscardPendingUse(GameTestHelper helper) {
        ServerPlayer player = player(helper, "lifecycle");
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 5));
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND));
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close(player, player.inventoryMenu));
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "closing discards pending use");
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND));
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
        AutoRefill.tick(player);
        check(player.getMainHandItem().isEmpty(), "logout discards preferences and pending use");
        helper.succeed();
    }

    private static int total(ServerPlayer player, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }
}
