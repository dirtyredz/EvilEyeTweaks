package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.storage.WornStorageFillGameTests;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;

import java.util.List;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The client's half of the recipe fill, run headless: what the server would publish for worn storage, through the real
 * wire codec, into the client's preview ({@link RecipeFillPreview}). A positive preview is what makes the viewer's "+"
 * enabled; zero or unsupported leaves it grey and the carried ingredients red.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ClientPreviewWornStorageGameTests {
    private ClientPreviewWornStorageGameTests() {
    }

    private static List<ItemStack> overTheWire(ServerPlayer player) {
        RecipeFillStatePayload sent = RecipeFillSessions.currentPayload(player);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        try {
            RecipeFillStatePayload.STREAM_CODEC.encode(buffer, sent);
            RecipeFillStatePayload received = RecipeFillStatePayload.STREAM_CODEC.decode(buffer);
            check(received.complete() && !received.entries().isEmpty(), "the state carries the worn storage: " + received.entries().size());
            return received.entries().stream().map(entry -> entry.prototype().copyWithCount(entry.count())).toList();
        } finally {
            buffer.release();
        }
    }

    private static void stock(ServerPlayer player) {
        ItemStack backpack = WornStorageFillGameTests.ironBackpack();
        WornStorageFillGameTests.wear(player, "back", backpack);
        var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
        handler.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 3));
        handler.setStackInSlot(1, new ItemStack(Items.OAK_PLANKS, 2));
    }

    private static int preview(ServerPlayer player, AbstractContainerMenu menu) {
        return RecipeFillPreview.batches(player, menu, "minecraft:crafting_table", overTheWire(player), 0);
    }

    @GameTest(template = EMPTY)
    public static void previewCountsWornBackpackOnTheCraftingTable(GameTestHelper helper) {
        ServerPlayer player = WornStorageFillGameTests.atTable(helper, "preview_table", 81);
        stock(player);
        int batches = preview(player, player.containerMenu);
        check(batches == 1, "five worn planks preview one batch of a four-plank recipe: " + batches);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void previewCountsWornBackpackOnTheEquipmentPanel(GameTestHelper helper) {
        WornStorageFillGameTests.agedWorld(helper);
        ServerPlayer player = io.github.dirtyredz.evileyetweaks.GameTestFixtures.player(helper, "worn_preview_panel");
        stock(player);
        var data = new io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData(
                io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData.PROTOCOL, 99,
                io.github.dirtyredz.evileyetweaks.integration.curios.CuriosEquipmentIntegration.topology(player));
        player.containerMenu = io.github.dirtyredz.evileyetweaks.integration.curios.CuriosEquipmentIntegration.createMenu(
                83, player.getInventory(), data, io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorInventory.of(player), true);
        int batches = preview(player, player.containerMenu);
        check(batches == 1, "the equipment panel previews the worn backpack too: " + batches);
        helper.succeed();
    }
}
