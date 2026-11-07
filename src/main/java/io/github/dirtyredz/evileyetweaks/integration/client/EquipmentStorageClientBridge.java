package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.storage.EquipmentStorageMenus;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageRequestPayload.Target;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentStorageTransitions;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.switching.EquipmentTrashRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Client half of the embedded storage tabs; loaded only on a physical client. Evil Eye Client supplies the screens;
 * this mod owns the menu type, its screen registration and the requests. Inter-mod contract (storage version 1), JDK
 * and Minecraft types only:
 *
 * <ul>
 *   <li>received {@value #SCREEN_FACTORY}: a {@code Supplier} of {@code Function<AbstractContainerMenu, Screen>}
 *       building the screen for an embedded storage menu (the native backpack menu subclass, the ender menu or the trash menu); it
 *       must return a {@code MenuAccess} screen over that menu.</li>
 *   <li>received {@code equipment_storage_status_v1} (routed to {@code ClientSinks}): refused switches.</li>
 *   <li>sent {@value #DESCRIPTION}: {@code Function<AbstractContainerMenu, CompoundTag>},
 *       {@code {Protocol, Kind, Session, Container, Capacity, Locked}} for a storage menu, {@code null} otherwise.</li>
 *   <li>sent {@value #REQUEST}: {@code Predicate<String>}; asks the server to switch the open panel menu to the target
 *       token ({@code equipment}, {@code backpack}, {@code ender}, and from 0.13.0 {@code trash}); true when the request
 *       was sent. {@code trash} goes out only when this connection also negotiated the trash channel; false otherwise,
 *       so the caller can fall back to {@code /trashcan}.</li>
 *   <li>sent {@value #AVAILABLE}: {@code BooleanSupplier}; true when a screen factory is registered and this
 *       connection negotiated storage-v1 (embedded tabs may be offered).</li>
 * </ul>
 */
public final class EquipmentStorageClientBridge {
    public static final String SCREEN_FACTORY = "equipment_storage_screen_v1";
    public static final String DESCRIPTION = "equipment_storage_description_v1";
    public static final String REQUEST = "equipment_storage_request_v1";
    public static final String AVAILABLE = "equipment_storage_available_v1";
    private static final Logger LOGGER = LoggerFactory.getLogger(EvilEyeTweaks.MOD_ID);

    private static volatile Function<AbstractContainerMenu, Screen> screenFactory;

    private EquipmentStorageClientBridge() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterMenuScreensEvent.class, EquipmentStorageClientBridge::registerScreen);
        modBus.addListener(InterModEnqueueEvent.class, EquipmentStorageClientBridge::enqueue);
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
        if (!ModList.get().isLoaded(EquipmentClientBridge.CLIENT)) {
            return;
        }
        Function<AbstractContainerMenu, CompoundTag> description = EquipmentStorageMenus::describe;
        Predicate<String> request = EquipmentStorageClientBridge::request;
        BooleanSupplier available = EquipmentStorageClientBridge::available;
        InterModComms.sendTo(EquipmentClientBridge.CLIENT, DESCRIPTION, () -> description);
        InterModComms.sendTo(EquipmentClientBridge.CLIENT, REQUEST, () -> request);
        InterModComms.sendTo(EquipmentClientBridge.CLIENT, AVAILABLE, () -> available);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerScreen(RegisterMenuScreensEvent event) {
        event.register(EquipmentStorageMenus.TYPE.get(), (MenuScreens.ScreenConstructor) (menu, inventory, title) ->
                screenFor((AbstractContainerMenu) menu, (Inventory) inventory, (Component) title));
    }

    private static Screen screenFor(AbstractContainerMenu menu, Inventory inventory, Component title) {
        Function<AbstractContainerMenu, Screen> factory = screenFactory;
        Screen screen = factory == null ? null : factory.apply(menu);
        if (screen instanceof AbstractContainerScreen<?> container && container.getMenu() == menu) {
            return screen;
        }
        LOGGER.warn("No embedded storage screen is registered; closing the storage menu");
        return new ClosingScreen(menu, inventory, title);
    }

    private static boolean available() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return screenFactory != null && connection != null && connection.hasChannel(EquipmentStorageRequestPayload.TYPE);
    }

    private static boolean trashNegotiated() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(EquipmentTrashRequestPayload.TYPE);
    }

    private static boolean request(String token) {
        Optional<Target> target = Target.fromToken(token);
        LocalPlayer player = Minecraft.getInstance().player;
        if (target.isEmpty() || player == null || !available() || !EquipmentStorageTransitions.panelMenu(player.containerMenu)) {
            return false;
        }
        int containerId = player.containerMenu.containerId;
        if (target.get() == Target.TRASH) {
            if (!trashNegotiated()) {
                return false;
            }
            PacketDistributor.sendToServer(new EquipmentTrashRequestPayload(containerId));
            return true;
        }
        PacketDistributor.sendToServer(new EquipmentStorageRequestPayload(containerId, target.get()));
        return true;
    }

    /** Shown only when no presentation is registered: closes the menu at once. */
    private static final class ClosingScreen extends AbstractContainerScreen<AbstractContainerMenu> {
        ClosingScreen(AbstractContainerMenu menu, Inventory inventory, Component title) {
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
