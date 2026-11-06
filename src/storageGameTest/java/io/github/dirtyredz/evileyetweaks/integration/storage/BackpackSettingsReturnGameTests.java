package io.github.dirtyredz.evileyetweaks.integration.storage;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.storage.sophisticated.EmbeddedBackpackMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.PanelTestPlayer;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.StorageKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackSettingsContainerMenu;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SophisticatedMenuProvider;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The settings round trip: the settings button replaces the embedded tab with Sophisticated's settings menu; leaving it
 * reopens a native backpack menu, which {@code BackpackSettingsReturn} turns back into the embedded tab over the same
 * backpack. Without the round trip flag a native menu stays native.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BackpackSettingsReturnGameTests {
    private static final ResourceLocation BACKPACK = ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", "backpack");

    private BackpackSettingsReturnGameTests() {
    }

    private static PanelTestPlayer withBackpack(GameTestHelper helper, String name) {
        PanelTestPlayer player = PanelTestPlayer.create(helper, name);
        player.getInventory().setItem(20, new ItemStack(BuiltInRegistries.ITEM.get(BACKPACK)));
        return player;
    }

    /** What Sophisticated's empty open payload does after the settings screen closes: a native menu over the context. */
    private static void reopenNative(PanelTestPlayer player, BackpackContext context) {
        player.openMenu(new SophisticatedMenuProvider((id, inventory, p) -> new BackpackContainer(id, p, context),
                Component.literal("Backpack"), false), buf -> context.toBuffer(buf, player));
    }

    @GameTest(template = EMPTY)
    public static void settingsRoundTripReturnsToTheEmbeddedTab(GameTestHelper helper) {
        PanelTestPlayer player = withBackpack(helper, "settings_return");
        check(StorageIntegrations.open(player, StorageKind.BACKPACK), "embedded tab open");
        EmbeddedBackpackMenu embedded = (EmbeddedBackpackMenu) player.containerMenu;
        BackpackContext context = embedded.getBackpackContext();
        embedded.openSettings();
        check(player.containerMenu instanceof BackpackSettingsContainerMenu, "settings menu replaced the embedded tab");
        reopenNative(player, context);
        check(player.containerMenu.getClass() == BackpackContainer.class, "Sophisticated reopened its native menu");
        player.containerMenu.setCarried(new ItemStack(Items.APPLE, 2));
        helper.succeedWhen(() -> {
            check(player.containerMenu instanceof EmbeddedBackpackMenu, "the embedded tab came back");
            check(player.containerMenu.getCarried().getCount() == 2, "the cursor came along");
        });
    }

    @GameTest(template = EMPTY)
    public static void nativeOpeningWithoutRoundTripStaysNative(GameTestHelper helper) {
        PanelTestPlayer player = withBackpack(helper, "settings_native");
        check(StorageIntegrations.open(player, StorageKind.BACKPACK), "embedded tab open");
        BackpackContext context = ((EmbeddedBackpackMenu) player.containerMenu).getBackpackContext();
        reopenNative(player, context);
        helper.runAfterDelay(3, () -> {
            check(player.containerMenu.getClass() == BackpackContainer.class, "a native opening is left alone");
            helper.succeed();
        });
    }
}
