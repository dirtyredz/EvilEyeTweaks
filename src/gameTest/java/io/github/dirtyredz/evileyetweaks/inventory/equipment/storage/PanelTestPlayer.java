package io.github.dirtyredz.evileyetweaks.inventory.equipment.storage;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import java.nio.charset.StandardCharsets;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A fake player whose {@code openMenu} really switches menus (the stock fake player ignores it): the old menu closes
 * through {@code doCloseContainer} (its {@code removed} cleanup and the close event run), the new one becomes
 * {@code containerMenu} (the open event fires), and the opening data is kept so a test can rebuild the client menu
 * from it. Nothing is sent.
 */
public final class PanelTestPlayer extends FakePlayer {
    private int counter;
    public RegistryFriendlyByteBuf lastOpeningData;
    public boolean lastClosedClient;

    private PanelTestPlayer(GameTestHelper helper, String name) {
        super(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(("evileye_tweaks:panel_" + name).getBytes(StandardCharsets.UTF_8)), "eet_p_" + name));
    }

    public static PanelTestPlayer create(GameTestHelper helper, String name) {
        PanelTestPlayer player = new PanelTestPlayer(helper, name);
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0));
        player.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        player.getInventory().clearContent();
        player.getEnderChestInventory().clearContent();
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        return player;
    }

    @Override
    public OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraDataWriter) {
        if (provider == null) {
            return OptionalInt.empty();
        }
        if (containerMenu != inventoryMenu) {
            lastClosedClient = provider.shouldTriggerClientSideContainerClosingOnOpen();
            doCloseContainer();
        }
        counter = counter % 100 + 1;
        AbstractContainerMenu menu = provider.createMenu(counter, getInventory(), this);
        if (menu == null) {
            return OptionalInt.empty();
        }
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess());
        if (extraDataWriter != null) {
            extraDataWriter.accept(buf);
        }
        lastOpeningData = buf;
        containerMenu = menu;
        NeoForge.EVENT_BUS.post(new PlayerContainerEvent.Open(this, menu));
        return OptionalInt.of(menu.containerId);
    }
}
