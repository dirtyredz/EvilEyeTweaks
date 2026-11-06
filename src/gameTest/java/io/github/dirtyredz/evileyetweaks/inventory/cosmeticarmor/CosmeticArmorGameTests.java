package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.player;

/** Real stacks in the owned cosmetic armour store: persistence, lifecycle, import and cosmetic-only semantics. */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CosmeticArmorGameTests {
    private static final String DEATH_BATCH = "evileye_tweaks_cosmetic_death";
    private static final String KEEP_BATCH = "evileye_tweaks_cosmetic_keep";

    private CosmeticArmorGameTests() {
    }

    private static ServerPlayer fresh(GameTestHelper helper, String name) {
        ServerPlayer player = player(helper, "cos_" + name);
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        CosmeticArmorInventory.forget(player);
        return player;
    }

    /** A component-rich helmet: name, enchantment, damage. */
    private static ItemStack richHelmet(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal("Crown of Tests"));
        helmet.setDamageValue(17);
        helmet.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION), 3);
        return helmet;
    }

    @GameTest(template = EMPTY)
    public static void stacksPersistThroughTheDocument(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "persist");
        ItemStack helmet = richHelmet(helper);
        CosmeticArmorInventory.of(player).setItem(3, helmet.copy());
        check(player.getPersistentData().contains(CosmeticArmorData.KEY), "document written on change");
        CosmeticArmorInventory.forget(player);
        ItemStack reloaded = CosmeticArmorInventory.of(player).getItem(3);
        check(ItemStack.isSameItemSameComponents(reloaded, helmet), "every component survives a reload: " + reloaded);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cosmeticArmourGivesNoArmour(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "noarmour");
        double before = player.getAttributeValue(Attributes.ARMOR);
        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        CosmeticArmorInventory.of(player).setItem(2, chest);
        player.tick();
        check(player.getAttributeValue(Attributes.ARMOR) == before, "cosmetic chestplate must not add armour");
        check(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(), "nothing is equipped");
        check(chest.getDamageValue() == 0, "no durability use");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cloneCarriesTheDocument(GameTestHelper helper) {
        ServerPlayer original = fresh(helper, "clone_old");
        ServerPlayer fresh = fresh(helper, "clone_new");
        CosmeticArmorInventory.of(original).setItem(0, new ItemStack(Items.GOLDEN_BOOTS));
        CosmeticArmorInventory.of(original).setSkinMask(0b0100);
        CosmeticArmorLifecycle.onClone(new PlayerEvent.Clone(fresh, original, true));
        CosmeticArmorInventory moved = CosmeticArmorInventory.of(fresh);
        check(moved.getItem(0).is(Items.GOLDEN_BOOTS), "boots carried over");
        check(moved.skinMask() == 0b0100, "skin flags carried over");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void importIsAtomicAndIdempotent(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "import");
        CompoundTag document = importDocument(helper, "abc123", 2);
        check(CosmeticArmorImport.apply(player, document) == CosmeticArmorImport.Result.IMPORTED, "first import lands");
        CosmeticArmorInventory inventory = CosmeticArmorInventory.of(player);
        check(inventory.getItem(3).is(Items.STICK) && inventory.getItem(3).getCount() == 2, "nonstandard stack kept as is");
        check("abc123".equals(inventory.snapshot().receipt().sourceHash()), "receipt stored with the contents");

        // Taking the migrated nonstandard stack out works; putting a stick back does not.
        EquipmentMenu menu = new EquipmentMenu(0, player.getInventory(),
                new EquipmentMenuData(EquipmentMenuData.PROTOCOL, 1, List.of()), inventory, true);
        menu.clicked(EquipmentSlotLayout.COSMETIC_START, 0, ClickType.PICKUP, player);
        check(menu.getCarried().getCount() == 2, "both sticks taken: " + menu.getCarried());
        check(!menu.getSlot(EquipmentSlotLayout.COSMETIC_START).mayPlace(new ItemStack(Items.STICK)), "UI refuses a stick");
        menu.setCarried(ItemStack.EMPTY);

        CosmeticArmorInventory.forget(player);
        check(CosmeticArmorImport.apply(player, document) == CosmeticArmorImport.Result.ALREADY_IMPORTED,
                "receipt survives the items moving out; no second import");
        check(CosmeticArmorInventory.of(player).isEmpty(), "nothing duplicated");
        check(CosmeticArmorImport.apply(player, importDocument(helper, "other", 1)) == CosmeticArmorImport.Result.CONFLICT,
                "a different source is a conflict");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void importRefusesPopulatedTargets(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "import_conflict");
        CosmeticArmorInventory.of(player).setItem(1, new ItemStack(Items.LEATHER_LEGGINGS));
        check(CosmeticArmorImport.apply(player, importDocument(helper, "h", 1)) == CosmeticArmorImport.Result.CONFLICT,
                "existing contents are never overwritten");
        check(CosmeticArmorInventory.of(player).getItem(1).is(Items.LEATHER_LEGGINGS), "existing contents kept");
        CompoundTag noReceipt = importDocument(helper, "h", 1);
        noReceipt.remove("Receipt");
        check(CosmeticArmorImport.apply(fresh(helper, "import_invalid"), noReceipt) == CosmeticArmorImport.Result.INVALID,
                "an import must carry a receipt");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changesAreSynchronised(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "sync");
        List<CosmeticArmorSnapshotPayload> sent = new ArrayList<>();
        CosmeticArmorSync.captureForTests((recipient, payload) -> {
            if (payload.player().equals(player.getUUID())) {
                sent.add(payload);
            }
        });
        try {
            CosmeticArmorInventory.of(player).setItem(2, new ItemStack(Items.IRON_CHESTPLATE));
        } finally {
            CosmeticArmorSync.captureForTests(null);
        }
        // A fake player is not in the player list, so the owner path delivers it.
        check(!sent.isEmpty() && sent.get(sent.size() - 1).stacks().get(2).is(Items.IRON_CHESTPLATE), "snapshot sent: " + sent);
        helper.succeed();
    }

    // keepInventory is a level-wide rule: each death test runs in its own batch and restores it afterwards.
    @BeforeBatch(batch = DEATH_BATCH)
    public static void dropsOn(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, level.getServer());
    }

    @AfterBatch(batch = DEATH_BATCH)
    public static void dropsOff(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, level.getServer());
    }

    @BeforeBatch(batch = KEEP_BATCH)
    public static void keepOn(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, level.getServer());
    }

    @AfterBatch(batch = KEEP_BATCH)
    public static void keepOff(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, level.getServer());
    }

    @GameTest(template = EMPTY, batch = DEATH_BATCH)
    public static void deathDropsCosmeticsAndKeepsTheReceipt(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "death");
        CosmeticArmorImport.apply(player, importDocument(helper, "dead", 1));
        CosmeticArmorInventory inventory = CosmeticArmorInventory.of(player);
        ItemStack cursed = new ItemStack(Items.LEATHER_BOOTS);
        cursed.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        inventory.setItem(0, cursed);
        List<ItemEntity> drops = new ArrayList<>();
        CosmeticArmorLifecycle.onDrops(new LivingDropsEvent(player, helper.getLevel().damageSources().generic(), drops, false));
        check(drops.size() == 1 && drops.get(0).getItem().is(Items.STICK), "the stick drops, the cursed boots vanish: " + drops);
        check(inventory.isEmpty(), "cosmetic slots emptied on death");
        check(inventory.snapshot().receipt() != null, "the import receipt survives death");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = KEEP_BATCH)
    public static void keepInventoryKeepsCosmetics(GameTestHelper helper) {
        ServerPlayer player = fresh(helper, "keep");
        CosmeticArmorInventory.of(player).setItem(3, new ItemStack(Items.TURTLE_HELMET));
        List<ItemEntity> drops = new ArrayList<>();
        CosmeticArmorLifecycle.onDrops(new LivingDropsEvent(player, helper.getLevel().damageSources().generic(), drops, false));
        check(drops.isEmpty(), "nothing drops with keepInventory");
        check(CosmeticArmorInventory.of(player).getItem(3).is(Items.TURTLE_HELMET), "helmet kept");
        helper.succeed();
    }

    /** An owned document as the migration mod builds it: {@code count} sticks on the head and a receipt. */
    static CompoundTag importDocument(GameTestHelper helper, String hash, int count) {
        CompoundTag[] stacks = new CompoundTag[CosmeticArmorData.SLOTS];
        stacks[3] = (CompoundTag) new ItemStack(Items.STICK, count).save(helper.getLevel().registryAccess());
        CompoundTag legacy = new CompoundTag();
        legacy.putString("Hidden", "somemod:thing");
        return new CosmeticArmorData(stacks, 0, new CosmeticArmorData.Receipt("cosmeticarmorreworked:cosarmor", hash), legacy).encode();
    }
}
