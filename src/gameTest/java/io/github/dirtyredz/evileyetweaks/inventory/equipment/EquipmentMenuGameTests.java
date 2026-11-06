package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorInventory;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/** The combined menu against a real player: transfers, crafting, closing, session checks and stale topology. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentMenuGameTests {
    private EquipmentMenuGameTests() {
    }

    private record Fixture(ServerPlayer player, EquipmentMenu menu, CosmeticArmorInventory cosmetic) {
    }

    private static Fixture open(GameTestHelper helper, String name) {
        ServerPlayer player = GameTestFixtures.player(helper, "eq_" + name);
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        for (int i = 0; i < 4; i++) {
            player.getInventory().armor.set(i, ItemStack.EMPTY);
        }
        player.getInventory().offhand.set(0, ItemStack.EMPTY);
        CosmeticArmorInventory cosmetic = CosmeticArmorInventory.of(player);
        cosmetic.clearContent();
        EquipmentMenu menu = new EquipmentMenu(7, player.getInventory(),
                new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 4242, List.of()), cosmetic, true);
        player.containerMenu = menu;
        return new Fixture(player, menu, cosmetic);
    }

    @GameTest(template = EMPTY)
    public static void shiftClickPrefersRealArmourAndNeverCosmetic(GameTestHelper helper) {
        Fixture f = open(helper, "armour");
        f.menu().getSlot(9).set(new ItemStack(Items.IRON_HELMET));
        f.menu().getSlot(10).set(new ItemStack(Items.GOLDEN_HELMET));
        f.menu().quickMoveStack(f.player(), 9);
        check(f.menu().getSlot(EquipmentSlotLayout.ARMOR_START).getItem().is(Items.IRON_HELMET), "iron helmet worn");
        f.menu().quickMoveStack(f.player(), 10);
        check(f.cosmetic().isEmpty(), "a second helmet never fills the cosmetic slot");
        check(f.menu().getSlot(36).getItem().is(Items.GOLDEN_HELMET), "it goes to the hotbar instead");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cosmeticSlotsTakeDirectPlacementAndReturnToInventory(GameTestHelper helper) {
        Fixture f = open(helper, "cosmetic");
        f.menu().setCarried(new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        f.menu().clicked(EquipmentSlotLayout.COSMETIC_START + 1, 0, ClickType.PICKUP, f.player());
        check(f.cosmetic().getItem(2).is(Items.CHAINMAIL_CHESTPLATE), "chest cosmetic accepts a chestplate (storage slot 2)");
        f.menu().setCarried(new ItemStack(Items.DIAMOND_BOOTS));
        f.menu().clicked(EquipmentSlotLayout.COSMETIC_START + 1, 0, ClickType.PICKUP, f.player());
        check(f.cosmetic().getItem(2).is(Items.CHAINMAIL_CHESTPLATE), "chest cosmetic refuses boots");
        f.menu().setCarried(ItemStack.EMPTY);
        f.menu().quickMoveStack(f.player(), EquipmentSlotLayout.COSMETIC_START + 1);
        check(f.cosmetic().isEmpty(), "shift-click empties the cosmetic slot");
        check(f.player().getInventory().countItem(Items.CHAINMAIL_CHESTPLATE) == 1, "back in the inventory");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void craftingProducesConsumesAndReturns(GameTestHelper helper) {
        Fixture f = open(helper, "craft");
        for (int i = EquipmentSlotLayout.CRAFT_START; i < EquipmentSlotLayout.CRAFT_END; i++) {
            f.menu().getSlot(i).set(new ItemStack(Items.OAK_PLANKS, 2));
        }
        check(f.menu().getSlot(EquipmentSlotLayout.RESULT).getItem().is(Items.CRAFTING_TABLE), "2x2 planks make a crafting table");
        f.menu().clicked(EquipmentSlotLayout.RESULT, 0, ClickType.QUICK_MOVE, f.player());
        check(f.player().getInventory().countItem(Items.CRAFTING_TABLE) == 2, "shift-click crafts until the grid runs out: "
                + f.player().getInventory().countItem(Items.CRAFTING_TABLE));
        check(f.menu().getSlot(1).getItem().isEmpty(), "ingredients consumed");

        f.menu().getSlot(2).set(new ItemStack(Items.STICK, 3));
        f.menu().setCarried(new ItemStack(Items.APPLE, 5));
        f.menu().removed(f.player());
        check(f.player().getInventory().countItem(Items.STICK) == 3, "crafting input returned on close");
        check(f.player().getInventory().countItem(Items.APPLE) == 5, "cursor returned on close");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void ordinaryClicksConserveItems(GameTestHelper helper) {
        Fixture f = open(helper, "clicks");
        f.menu().getSlot(12).set(new ItemStack(Items.COBBLESTONE, 40));
        f.menu().getSlot(13).set(new ItemStack(Items.COBBLESTONE, 30));
        Map<String, Integer> before = GameTestFixtures.multiset(f.menu());
        f.menu().clicked(12, 1, ClickType.PICKUP, f.player());
        f.menu().clicked(20, 0, ClickType.PICKUP, f.player());
        f.menu().clicked(13, 0, ClickType.SWAP, f.player());
        f.menu().clicked(20, 0, ClickType.PICKUP_ALL, f.player());
        f.menu().clicked(20, 0, ClickType.PICKUP, f.player());
        check(before.equals(GameTestFixtures.multiset(f.menu())), "click modes conserve items: " + GameTestFixtures.multiset(f.menu()));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pickAllNeverStripsEquipment(GameTestHelper helper) {
        Fixture f = open(helper, "pickall");
        f.menu().getSlot(EquipmentSlotLayout.ARMOR_START).set(new ItemStack(Items.LEATHER_HELMET));
        f.cosmetic().setItem(3, new ItemStack(Items.LEATHER_HELMET));
        ItemStack probe = new ItemStack(Items.LEATHER_HELMET);
        check(!f.menu().canTakeItemForPickAll(probe, f.menu().getSlot(EquipmentSlotLayout.ARMOR_START)), "armour excluded");
        check(!f.menu().canTakeItemForPickAll(probe, f.menu().getSlot(EquipmentSlotLayout.COSMETIC_START)), "cosmetic excluded");
        check(f.menu().canTakeItemForPickAll(probe, f.menu().getSlot(9)), "inventory included");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void visibilityNeedsTheCurrentSession(GameTestHelper helper) {
        Fixture f = open(helper, "session");
        EquipmentVisibilityPayload wrong = new EquipmentVisibilityPayload(f.menu().containerId, 1, 0b1000, List.of());
        check(!EquipmentVisibilityPayload.applyTo(f.player(), wrong), "a wrong session is refused");
        check(f.cosmetic().skinMask() == 0, "nothing changed");
        EquipmentVisibilityPayload wrongContainer = new EquipmentVisibilityPayload(f.menu().containerId + 1, 4242, 0b1000, List.of());
        check(!EquipmentVisibilityPayload.applyTo(f.player(), wrongContainer), "a wrong container is refused");
        EquipmentVisibilityPayload right = new EquipmentVisibilityPayload(f.menu().containerId, 4242, 0b1000, List.of());
        check(EquipmentVisibilityPayload.applyTo(f.player(), right), "the current session applies");
        check(f.cosmetic().skinMask() == 0b1000, "head shows skin");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void malformedVisibilityDocumentsAreDropped(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Container", 1);
        tag.putInt("Session", 2);
        tag.putInt("SkinMask", 16);
        check(EquipmentVisibilityPayload.fromTag(tag).isEmpty(), "mask out of range");
        tag.putInt("SkinMask", 1);
        ListTag entries = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", "");
        entries.add(entry);
        tag.put("Entries", entries);
        check(EquipmentVisibilityPayload.fromTag(tag).isEmpty(), "empty identifier");
        check(EquipmentVisibilityPayload.fromTag(new CompoundTag()).isEmpty(), "missing session");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void staleSessionsRejectClicks(GameTestHelper helper) {
        Fixture f = open(helper, "stale");
        f.menu().getSlot(9).set(new ItemStack(Items.DIRT, 5));
        f.menu().invalidate();
        f.menu().clicked(9, 0, ClickType.PICKUP, f.player());
        check(f.menu().getCarried().isEmpty() && f.menu().getSlot(9).getItem().getCount() == 5, "click ignored");
        check(!f.menu().stillValid(f.player()), "the server closes it on its next tick");
        check(!EquipmentVisibilityPayload.applyTo(f.player(),
                new EquipmentVisibilityPayload(f.menu().containerId, 4242, 1, List.of())), "visibility refused too");
        helper.succeed();
    }
}
