package io.github.dirtyredz.evileyetweaks.pickup;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.PickupSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/**
 * Real item entities touched by a fake player, with a stand-in "backpack" listener at normal priority
 * that takes stacks named {@code eet_backpack_*} the way backpack mods do. Receipts are captured
 * instead of sent; inventories and entity stacks prove nothing was moved by the producer itself.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PickupReceiptGameTests {
    private static final String BATCH = "evileye_tweaks_pickup";
    private static final String DISABLED = "evileye_tweaks_pickup_disabled";
    private static final List<Receipt> RECEIPTS = Collections.synchronizedList(new ArrayList<>());
    private static boolean listening;

    private record Receipt(ServerPlayer player, ItemStack stack) {
    }

    private PickupReceiptGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void capture(ServerLevel level) {
        start(PickupSettings.DEFAULT);
    }

    @BeforeBatch(batch = DISABLED)
    public static void captureDisabled(ServerLevel level) {
        start(new PickupSettings(false));
    }

    @AfterBatch(batch = BATCH)
    public static void release(ServerLevel level) {
        stop();
    }

    @AfterBatch(batch = DISABLED)
    public static void releaseDisabled(ServerLevel level) {
        stop();
    }

    private static synchronized void start(PickupSettings settings) {
        if (!listening) {
            NeoForge.EVENT_BUS.addListener(ItemEntityPickupEvent.Pre.class, PickupReceiptGameTests::fakeBackpack);
            listening = true;
        }
        RECEIPTS.clear();
        TweaksConfig.applyPickup(settings);
        PickupReceiptProducer.captureForTests((player, stack) -> RECEIPTS.add(new Receipt(player, stack.copy())));
    }

    private static void stop() {
        PickupReceiptProducer.captureForTests(null);
        TweaksConfig.reload();
    }

    /** Takes everything ({@code _all}), half ({@code _half}) or the whole entity ({@code _remove}). */
    private static void fakeBackpack(ItemEntityPickupEvent.Pre event) {
        ItemStack stack = event.getItemEntity().getItem();
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name == null || !name.getString().startsWith("eet_backpack_")) {
            return;
        }
        switch (name.getString()) {
            case "eet_backpack_all" -> {
                stack.setCount(0);
                event.setCanPickup(TriState.FALSE);
            }
            case "eet_backpack_half" -> stack.shrink(stack.getCount() / 2);
            case "eet_backpack_remove" -> {
                event.getItemEntity().discard();
                event.setCanPickup(TriState.FALSE);
            }
            default -> {
            }
        }
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, stack);
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static ItemStack named(String name, int count) {
        ItemStack stack = new ItemStack(Items.COBBLESTONE, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static List<Receipt> receiptsFor(ServerPlayer player) {
        synchronized (RECEIPTS) {
            return RECEIPTS.stream().filter(r -> r.player() == player).toList();
        }
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void ordinaryPickupHasNoReceipt(GameTestHelper helper) {
        ServerPlayer player = player(helper, "pickup_plain");
        ItemEntity entity = drop(helper, new ItemStack(Items.COBBLESTONE, 12));
        entity.playerTouch(player);
        check(player.getInventory().countItem(Items.COBBLESTONE) == 12, "the player should receive all 12 items");
        check(receiptsFor(player).isEmpty(), "inventory pick-ups are reported by the vanilla take packet, not a receipt");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void fullyAbsorbedStackIsReceipted(GameTestHelper helper) {
        ServerPlayer player = player(helper, "pickup_all");
        ItemEntity entity = drop(helper, named("eet_backpack_all", 20));
        entity.playerTouch(player);
        List<Receipt> receipts = receiptsFor(player);
        check(receipts.size() == 1, "expected one receipt, got " + receipts.size());
        check(receipts.get(0).stack().getCount() == 20, "the receipt should report all 20 items");
        check(receipts.get(0).stack().is(Items.COBBLESTONE), "the receipt should carry the item");
        check(player.getInventory().countItem(Items.COBBLESTONE) == 0, "the backpack, not the inventory, took the items");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void partiallyAbsorbedStackReceiptsOnlyTheAbsorbedPart(GameTestHelper helper) {
        ServerPlayer player = player(helper, "pickup_half");
        ItemEntity entity = drop(helper, named("eet_backpack_half", 20));
        entity.playerTouch(player);
        List<Receipt> receipts = receiptsFor(player);
        check(receipts.size() == 1, "expected one receipt, got " + receipts.size());
        check(receipts.get(0).stack().getCount() == 10, "the receipt should report the 10 absorbed items, got "
                + receipts.get(0).stack().getCount());
        check(player.getInventory().countItem(Items.COBBLESTONE) == 10, "the other 10 reach the inventory normally");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = BATCH)
    public static void removedEntityIsReceiptedWhole(GameTestHelper helper) {
        ServerPlayer player = player(helper, "pickup_remove");
        ItemEntity entity = drop(helper, named("eet_backpack_remove", 7));
        entity.playerTouch(player);
        List<Receipt> receipts = receiptsFor(player);
        check(receipts.size() == 1 && receipts.get(0).stack().getCount() == 7, "a discarded entity reports its whole stack");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = DISABLED)
    public static void disabledSettingSendsNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper, "pickup_disabled");
        ItemEntity entity = drop(helper, named("eet_backpack_all", 5));
        entity.playerTouch(player);
        check(receiptsFor(player).isEmpty(), "backpackReceipts = false must not send receipts");
        helper.succeed();
    }
}
