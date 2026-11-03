package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentOpenPayload;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentVisibilityPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Client half of the equipment hand-off; loaded only on a physical client. The presentation mod (Evil Eye Client)
 * supplies the screen; this mod owns the menu type, its screen registration and the requests. Inter-mod contract
 * (version 1), JDK and Minecraft types only:
 *
 * <ul>
 *   <li>received {@value #SCREEN_FACTORY}: a {@code Supplier} of {@code Function<AbstractContainerMenu, Screen>}
 *       building the equipment screen (the screen must be a {@code MenuAccess}).</li>
 *   <li>sent {@value #DESCRIPTION}: {@code Function<AbstractContainerMenu, CompoundTag>}, the menu's presentation
 *       description ({@link EquipmentMenu#describe()}) or {@code null} for any other menu.</li>
 *   <li>sent {@value #OPEN}: {@code BooleanSupplier}; requests the menu and returns true only when the server
 *       negotiated it and a screen factory is registered (the caller then skips its own opening).</li>
 *   <li>sent {@value #VISIBILITY}: {@code Consumer<CompoundTag>} taking
 *       {@code {Container, Session, SkinMask, Entries: [{Id, Index, Render}]}}; malformed documents are dropped.</li>
 * </ul>
 */
public final class EquipmentClientBridge {
    public static final String CLIENT = "evileye_client";
    public static final String SCREEN_FACTORY = "equipment_screen_v1";
    public static final String DESCRIPTION = "equipment_menu_description_v1";
    public static final String OPEN = "equipment_open_v1";
    public static final String VISIBILITY = "equipment_visibility_v1";
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);

    private static volatile Function<AbstractContainerMenu, Screen> screenFactory;

    private EquipmentClientBridge() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterMenuScreensEvent.class, EquipmentClientBridge::registerScreen);
        modBus.addListener(InterModEnqueueEvent.class, EquipmentClientBridge::enqueue);
    }

    @SuppressWarnings("unchecked")
    public static boolean acceptScreenFactory(Object factory) {
        if (factory instanceof Function<?, ?> function) {
            screenFactory = (Function<AbstractContainerMenu, Screen>) function;
            return true;
        }
        return false;
    }

    private static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded(CLIENT)) {
            return;
        }
        Function<AbstractContainerMenu, CompoundTag> description = EquipmentMenus::describe;
        BooleanSupplier open = EquipmentClientBridge::requestOpen;
        Consumer<CompoundTag> visibility = EquipmentClientBridge::sendVisibility;
        InterModComms.sendTo(CLIENT, DESCRIPTION, () -> description);
        InterModComms.sendTo(CLIENT, OPEN, () -> open);
        InterModComms.sendTo(CLIENT, VISIBILITY, () -> visibility);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerScreen(RegisterMenuScreensEvent event) {
        // Raw: the presentation class is unknown here; whatever the factory returns is a MenuAccess screen.
        event.register(EquipmentMenus.TYPE.get(), (MenuScreens.ScreenConstructor) (menu, inventory, title) ->
                screenFor((EquipmentMenu) menu, (Inventory) inventory, (Component) title));
    }

    private static Screen screenFor(EquipmentMenu menu, Inventory inventory, Component title) {
        Function<AbstractContainerMenu, Screen> factory = screenFactory;
        Screen screen = factory == null ? null : factory.apply(menu);
        if (screen instanceof AbstractContainerScreen<?> container && container.getMenu() == menu) {
            return screen;
        }
        LOGGER.warn("No equipment screen is registered; closing the equipment menu");
        return new ClosingScreen(menu, inventory, title);
    }

    /** True when the server negotiated the equipment menu and a presentation is registered; then sends the request. */
    private static boolean requestOpen() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        LocalPlayer player = minecraft.player;
        if (!EquipmentOpenPolicy.allowed(screenFactory, player != null, connection != null && connection.hasChannel(EquipmentOpenPayload.TYPE))) {
            return false;
        }
        // The server moves an inventory-cursor stack to the new menu itself; drop the client's stale copy.
        if (player.containerMenu == player.inventoryMenu) {
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        PacketDistributor.sendToServer(EquipmentOpenPayload.INSTANCE);
        return true;
    }

    private static void sendVisibility(CompoundTag request) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(EquipmentVisibilityPayload.TYPE)) {
            return;
        }
        EquipmentVisibilityPayload.fromTag(request).ifPresent(PacketDistributor::sendToServer);
    }

    /** Shown only when no presentation is registered: closes the menu at once (never a fake editable panel). */
    private static final class ClosingScreen extends AbstractContainerScreen<EquipmentMenu> {
        ClosingScreen(EquipmentMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Override
        protected void init() {
            super.init();
            onClose();
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        }
    }
}
