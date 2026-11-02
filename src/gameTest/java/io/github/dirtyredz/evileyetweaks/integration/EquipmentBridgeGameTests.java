package io.github.dirtyredz.evileyetweaks.integration;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorData;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorImport;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.BiFunction;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The cross-mod boundaries, exercised through the same plain JDK/Minecraft types the inter-mod messages carry: the
 * live import callback offered to the migration mod, and server-side opening validation.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentBridgeGameTests {
    private EquipmentBridgeGameTests() {
    }

    @GameTest(template = EMPTY)
    public static void importCallbackSpeaksPlainTypes(GameTestHelper helper) {
        ServerPlayer player = GameTestFixtures.player(helper, "bridge_import");
        player.getPersistentData().remove(CosmeticArmorData.KEY);
        BiFunction<ServerPlayer, CompoundTag, Boolean> importer = CosmeticArmorImport::importInto;
        CompoundTag[] stacks = new CompoundTag[CosmeticArmorData.SLOTS];
        stacks[1] = (CompoundTag) new ItemStack(Items.IRON_LEGGINGS).save(helper.getLevel().registryAccess());
        CompoundTag document = new CosmeticArmorData(stacks, 0b0010,
                new CosmeticArmorData.Receipt("cosmeticarmorreworked:cosarmor", "feed"), null).encode();
        check(importer.apply(player, document), "import accepted");
        check(importer.apply(player, document), "repeat answers true without importing again");
        CompoundTag broken = document.copy();
        broken.putInt("Version", 99);
        check(!importer.apply(GameTestFixtures.player(helper, "bridge_import_bad"), broken), "unknown versions refused");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void spectatorsCannotOpen(GameTestHelper helper) {
        ServerPlayer player = GameTestFixtures.player(helper, "bridge_spectator");
        player.setGameMode(GameType.SPECTATOR);
        try {
            check(!EquipmentMenus.open(player), "spectators are refused");
        } finally {
            player.setGameMode(GameType.SURVIVAL);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void refusedOpeningKeepsTheCursorStack(GameTestHelper helper) {
        // A fake player never gets a menu opened (FakePlayer.openMenu is a no-op): the carried stack must survive.
        ServerPlayer player = GameTestFixtures.player(helper, "bridge_cursor");
        player.inventoryMenu.setCarried(new ItemStack(Items.EMERALD, 7));
        EquipmentMenus.open(player);
        int held = player.getInventory().countItem(Items.EMERALD) + (player.containerMenu.getCarried().is(Items.EMERALD)
                ? player.containerMenu.getCarried().getCount() : 0);
        check(held == 7, "all seven emeralds kept: " + held);
        helper.succeed();
    }
}
