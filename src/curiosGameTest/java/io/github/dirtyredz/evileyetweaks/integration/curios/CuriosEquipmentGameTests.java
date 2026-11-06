package io.github.dirtyredz.evileyetweaks.integration.curios;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorInventory;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentVisibilityPayload;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioCanUnequipEvent;
import top.theillusivec4.curios.api.type.ICuriosMenu;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.inventory.CurioSlot;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * Opt-in Curios contract ({@code -PcuriosContractTests}): the equipment menu over Curios's real handlers. Test slot
 * types (resources): {@code eetest_ring} 49 slots with cosmetics, {@code eetest_charm} 2 functional-only,
 * {@code eetest_hidden} not shown in GUIs, {@code eetest_locked} render toggle disabled. Valid items: nuggets.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CuriosEquipmentGameTests {
    private static volatile boolean vetoIronUnequip;

    static {
        NeoForge.EVENT_BUS.addListener(CurioCanUnequipEvent.class, event -> {
            if (vetoIronUnequip && event.getStack().is(Items.IRON_NUGGET)) {
                event.setUnequipResult(TriState.FALSE);
            }
        });
    }

    private CuriosEquipmentGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = GameTestFixtures.player(helper, "curio_" + name);
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> inventory.getCurios().values().forEach(handler -> {
            for (int i = 0; i < handler.getSlots(); i++) {
                handler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
                handler.getCosmeticStacks().setStackInSlot(i, ItemStack.EMPTY);
                handler.getRenders().set(i, true);
            }
        }));
        return player;
    }

    private static EquipmentMenu open(ServerPlayer player) {
        EquipmentMenuData data = new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 99, CuriosEquipmentIntegration.topology(player));
        EquipmentMenu menu = CuriosEquipmentIntegration.createMenu(3, player.getInventory(), data, CosmeticArmorInventory.of(player), true);
        player.containerMenu = menu;
        return menu;
    }

    private static int index(EquipmentMenu menu, String identifier, int index, boolean cosmetic) {
        int i = menu.curios().indexOf(new CurioSlotId(identifier, index, cosmetic));
        return i < 0 ? -1 : EquipmentSlotLayout.CURIO_START + i;
    }

    private static ICurioStacksHandler handler(ServerPlayer player, String identifier) {
        return CuriosApi.getCuriosInventory(player).flatMap(i -> i.getStacksHandler(identifier)).orElseThrow();
    }

    @GameTest(template = EMPTY)
    public static void topologyIsPairedAndHonest(GameTestHelper helper) {
        ServerPlayer player = player(helper, "topology");
        List<CurioSlotId> ids = CuriosEquipmentIntegration.topology(player);
        long ringCosmetics = ids.stream().filter(id -> id.identifier().equals("eetest_ring") && id.cosmetic()).count();
        check(ringCosmetics == 49, "49 cosmetic-capable ring slots: " + ringCosmetics);
        check(ids.stream().noneMatch(id -> id.identifier().equals("eetest_charm") && id.cosmetic()), "no fabricated charm cosmetics");
        check(ids.stream().filter(id -> id.identifier().equals("eetest_charm")).count() == 2, "both charm slots");
        check(ids.stream().noneMatch(id -> id.identifier().equals("eetest_hidden")), "hidden types are not shown");
        check(ids.get(0).equals(new CurioSlotId("eetest_ring", 0, false)) && ids.get(1).equals(new CurioSlotId("eetest_ring", 0, true)),
                "functional then cosmetic per index: " + ids.subList(0, 2));
        EquipmentMenu menu = open(player);
        check(menu.getSlot(index(menu, "eetest_ring", 0, false)) instanceof CurioSlot, "a real Curios slot");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bothLayersEditTheirOwnHandlersAtOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper, "layers");
        EquipmentMenu menu = open(player);
        menu.setCarried(new ItemStack(Items.GOLD_NUGGET));
        menu.clicked(index(menu, "eetest_ring", 3, false), 0, ClickType.PICKUP, player);
        menu.setCarried(new ItemStack(Items.IRON_NUGGET));
        menu.clicked(index(menu, "eetest_ring", 3, true), 0, ClickType.PICKUP, player);
        ICurioStacksHandler ring = handler(player, "eetest_ring");
        check(ring.getStacks().getStackInSlot(3).is(Items.GOLD_NUGGET), "functional layer holds gold");
        check(ring.getCosmeticStacks().getStackInSlot(3).is(Items.IRON_NUGGET), "cosmetic layer holds iron");
        check(menu.getCarried().isEmpty(), "cursor empty");
        EquipmentMenu again = open(player);
        check(ring.getStacks().getStackInSlot(3).is(Items.GOLD_NUGGET) && again.getSlot(index(again, "eetest_ring", 3, false))
                .getItem().is(Items.GOLD_NUGGET), "reopening moves nothing");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nativeValidationAndVetoesApply(GameTestHelper helper) {
        ServerPlayer player = player(helper, "vetoes");
        EquipmentMenu menu = open(player);
        check(!menu.getSlot(index(menu, "eetest_ring", 0, false)).mayPlace(new ItemStack(Items.STICK)), "Curios refuses an invalid item");
        handler(player, "eetest_ring").getStacks().setStackInSlot(1, new ItemStack(Items.IRON_NUGGET));
        vetoIronUnequip = true;
        try {
            check(!menu.getSlot(index(menu, "eetest_ring", 1, false)).mayPickup(player), "an unequip veto holds");
        } finally {
            vetoIronUnequip = false;
        }
        check(menu.getSlot(index(menu, "eetest_ring", 1, false)).mayPickup(player), "and lifts");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void quickMoveFillsFunctionalSlotsOnly(GameTestHelper helper) {
        ServerPlayer player = player(helper, "quickmove");
        EquipmentMenu menu = open(player);
        menu.getSlot(9).set(new ItemStack(Items.GOLD_NUGGET, 3));
        menu.quickMoveStack(player, 9);
        ICurioStacksHandler ring = handler(player, "eetest_ring");
        check(ring.getStacks().getStackInSlot(0).is(Items.GOLD_NUGGET), "first functional ring slot filled");
        for (int i = 0; i < ring.getSlots(); i++) {
            check(ring.getCosmeticStacks().getStackInSlot(i).isEmpty(), "cosmetic ring " + i + " untouched");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void renderFlagsAddressHandlerIndices(GameTestHelper helper) {
        ServerPlayer player = player(helper, "render");
        EquipmentMenu menu = open(player);
        EquipmentVisibilityPayload request = new EquipmentVisibilityPayload(menu.containerId, menu.session(), 0, List.of(
                new EquipmentVisibilityPayload.Entry("eetest_ring", 5, false),
                new EquipmentVisibilityPayload.Entry("eetest_locked", 0, false),
                new EquipmentVisibilityPayload.Entry("eetest_hidden", 0, false)));
        check(EquipmentVisibilityPayload.applyTo(player, request), "request accepted");
        check(!handler(player, "eetest_ring").getRenders().get(5), "ring 5 hidden");
        check(handler(player, "eetest_ring").getRenders().get(4), "ring 4 untouched");
        check(handler(player, "eetest_locked").getRenders().get(0), "a type without render toggling is unchanged");
        check(handler(player, "eetest_hidden").getRenders().get(0), "a type not in the menu is unchanged");
        check(menu.stillValid(player), "render changes do not invalidate the session");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void topologyChangesCloseSafely(GameTestHelper helper) {
        ServerPlayer player = player(helper, "grow");
        EquipmentMenu menu = open(player);
        menu.getSlot(9).set(new ItemStack(Items.GOLD_NUGGET, 2));
        ICurioStacksHandler charm = handler(player, "eetest_charm");
        charm.grow(1);
        try {
            int ring = index(menu, "eetest_ring", 0, false);
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(9, 0, ClickType.PICKUP, player);
            check(menu.getCarried().isEmpty() && menu.getSlot(9).getItem().getCount() == 2, "stale click ignored");
            check(handler(player, "eetest_ring").getStacks().getStackInSlot(0).isEmpty() && ring >= 0, "nothing moved");
            check(!menu.stillValid(player), "the server closes the stale session");
        } finally {
            charm.shrink(1);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void equipAndUnequipWithUnchangedLayoutKeepsTheSession(GameTestHelper helper) {
        ServerPlayer player = player(helper, "stable");
        EquipmentMenu menu = open(player);
        int charm = index(menu, "eetest_charm", 0, false);
        menu.getSlot(charm).set(new ItemStack(Items.GOLD_NUGGET));
        ((ICuriosMenu) menu).resetSlots();
        check(menu.stillValid(player), "reset after equipping, layout unchanged");
        menu.getSlot(charm).set(ItemStack.EMPTY);
        ((ICuriosMenu) menu).resetSlots();
        check(menu.stillValid(player) && !menu.invalidated(), "reset after taking the item out, layout unchanged");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void slotModifierRemovalInvalidatesAndReplacementCoversTheNewLayout(GameTestHelper helper) {
        ServerPlayer player = player(helper, "modifier");
        ICurioStacksHandler charm = handler(player, "eetest_charm");
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "pouch_like");
        charm.addTransientModifier(new AttributeModifier(id, 1, AttributeModifier.Operation.ADD_VALUE));
        charm.update();
        int grown = charm.getSlots();
        EquipmentMenu menu = open(player);
        check(menu.stillValid(player), "opened over the grown layout");
        charm.removeModifier(id);
        charm.update();
        check(charm.getSlots() == grown - 1, "the modifier really removed a slot: " + charm.getSlots());
        ((ICuriosMenu) menu).resetSlots();
        check(menu.invalidated() && !menu.stillValid(player), "a real slot-count change invalidates");
        EquipmentMenuData data = new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 100, CuriosEquipmentIntegration.topology(player));
        check(data.curios().stream().filter(c -> c.identifier().equals("eetest_charm")).count() == grown - 1,
                "a replacement panel opens over the new layout");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void creativeCloneUsesTheSlotExtension(GameTestHelper helper) {
        ServerPlayer player = player(helper, "clone");
        player.setGameMode(GameType.CREATIVE);
        try {
            handler(player, "eetest_ring").getStacks().setStackInSlot(2, new ItemStack(Items.GOLD_NUGGET));
            EquipmentMenu menu = open(player);
            menu.clicked(index(menu, "eetest_ring", 2, false), 2, ClickType.CLONE, player);
            check(menu.getCarried().is(Items.GOLD_NUGGET) && menu.getCarried().getCount() == Items.GOLD_NUGGET.getDefaultMaxStackSize(),
                    "clone gives a full stack: " + menu.getCarried());
            check(handler(player, "eetest_ring").getStacks().getStackInSlot(2).getCount() == 1, "original untouched");
        } finally {
            player.setGameMode(GameType.SURVIVAL);
        }
        helper.succeed();
    }
}
