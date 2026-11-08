package io.github.dirtyredz.evileyetweaks.integration.client;

import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.menu.CraftingMenuAccess;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillRequestPayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillResultPayload;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.network.RecipeFillStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Function;

/**
 * Client-only recipe fill contract with Evil Eye Client (version 1). Holds the fill token and carried availability the
 * server published for the open menu, bound to that menu object and connection. Its own token domain: spending it never
 * spends the sort/transfer {@link SnapshotTicket}s, nor the reverse. Sent to Evil Eye Client:
 *
 * <ul>
 *   <li>{@code recipe_fill_preview_v1}: {@code Function<String, Integer>}, recipe id to the batches a maximum fill would
 *       place on the open menu (0 when none), or -1 when the menu or recipe is not one a fill supports (keep the viewer's
 *       own handling). Ownership does not depend on the token, so a spent or pending token never falls back.</li>
 *   <li>{@code recipe_fill_availability_v1}: {@code Function<AbstractContainerMenu, List<ItemStack>>}, copies of the
 *       carried stacks (counts may exceed a stack) for that menu, or null when the menu is not owned.</li>
 *   <li>{@code recipe_fill_request_v1}: {@code Function<CompoundTag, Boolean>} taking {@code {Recipe: id, Amount: int}}
 *       ({@code Amount} {@link Integer#MAX_VALUE} = as many as fit); true when the request was sent.</li>
 * </ul>
 * Results arrive through the {@code recipe_fill_status_v1} sink ({@link ClientSinks}).
 */
public final class RecipeFillClientBridge {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(RecipeFillClientBridge.class);
    private static AbstractContainerMenu menu;
    private static long token;
    private static Object connection;
    private static List<ItemStack> available = List.of();
    private static int revision;

    private RecipeFillClientBridge() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(InterModEnqueueEvent.class, RecipeFillClientBridge::enqueue);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> clear());
    }

    private static void enqueue(InterModEnqueueEvent event) {
        if (!ModList.get().isLoaded("evileye_client")) return;
        Function<String, Integer> preview = RecipeFillClientBridge::preview;
        Function<AbstractContainerMenu, List<ItemStack>> availability = current -> owned(current) ? copies() : null;
        Function<CompoundTag, Boolean> request = RecipeFillClientBridge::request;
        InterModComms.sendTo("evileye_client", "recipe_fill_preview_v1", () -> preview);
        InterModComms.sendTo("evileye_client", "recipe_fill_availability_v1", () -> availability);
        InterModComms.sendTo("evileye_client", "recipe_fill_request_v1", () -> request);
        java.util.function.Supplier<Integer> revisionSupplier = () -> revision;
        InterModComms.sendTo("evileye_client", "recipe_fill_revision_v1", () -> revisionSupplier);
    }

    private static void clear() {
        menu = null;
        token = 0;
        connection = null;
        available = List.of();
        revision++;
        RecipeFillPreview.clear();
    }

    public static void accept(RecipeFillStatePayload payload) {
        var client = Minecraft.getInstance();
        clear();
        if (client.player == null || client.player.containerMenu.containerId != payload.container() || payload.token() == 0) {
            LOGGER.info("Recipe fill state dropped: container {} token {} (open menu {})", payload.container(), payload.token(),
                    client.player == null ? "none" : client.player.containerMenu.containerId);
            return;
        }
        menu = client.player.containerMenu;
        token = payload.token();
        connection = client.getConnection();
        available = payload.entries().stream().map(entry -> entry.prototype().copyWithCount(entry.count())).toList();
        LOGGER.info("Recipe fill state accepted: container {}, {} carried stack kinds, revision {}", payload.container(), available.size(), revision);
    }

    public static void accept(RecipeFillResultPayload payload) {
        LOGGER.info("Recipe fill result: {}", payload.outcome().id());
        ClientSinks.deliverRecipeFillStatus(payload.outcome().id());
    }

    /** True when the server published a fill for {@code current} on this connection and negotiated the request. */
    private static boolean owned(AbstractContainerMenu current) {
        var client = Minecraft.getInstance();
        return current != null && current == menu && connection == client.getConnection() && client.getConnection() != null
                && client.getConnection().hasChannel(RecipeFillRequestPayload.TYPE) && CraftingMenuAccess.supported(current);
    }

    private static List<ItemStack> copies() {
        return available.stream().map(ItemStack::copy).toList();
    }

    private static Integer preview(String recipeId) {
        var player = Minecraft.getInstance().player;
        if (recipeId == null || player == null) return RecipeFillPreview.UNSUPPORTED;
        if (!owned(player.containerMenu)) {
            note(player.containerMenu, recipeId, "not owned (" + ownership(player.containerMenu) + ")");
            return RecipeFillPreview.UNSUPPORTED;
        }
        int batches = RecipeFillPreview.batches(player, player.containerMenu, recipeId, available, revision);
        note(player.containerMenu, recipeId, "batches " + batches);
        return batches;
    }

    /** Why {@link #owned} is false for {@code current}: the first failing link, for the one-line diagnostic. */
    private static String ownership(AbstractContainerMenu current) {
        var client = Minecraft.getInstance();
        if (current == null) return "no menu";
        if (current != menu) return "no state published for container " + current.containerId + " " + current.getClass().getSimpleName();
        if (connection != client.getConnection() || client.getConnection() == null) return "connection changed";
        if (!client.getConnection().hasChannel(RecipeFillRequestPayload.TYPE)) return "request channel not negotiated";
        return CraftingMenuAccess.supported(current) ? "owned" : "menu not supported";
    }

    private static AbstractContainerMenu notedMenu;
    private static final java.util.Map<String, String> NOTED = new java.util.HashMap<>();

    /** Logs the verdict for {@code recipeId} on {@code current} when it differs from the last one logged (viewers ask every frame). */
    private static void note(AbstractContainerMenu current, String recipeId, String verdict) {
        if (current != notedMenu) {
            notedMenu = current;
            NOTED.clear();
        }
        if (!verdict.equals(NOTED.put(recipeId, verdict)) && NOTED.size() <= 64) {
            LOGGER.info("Recipe fill preview of {} on container {}: {}", recipeId, current == null ? "none" : current.containerId, verdict);
        }
    }

    private static Boolean request(CompoundTag action) {
        var player = Minecraft.getInstance().player;
        if (player == null || action == null || !owned(player.containerMenu) || token == 0
                || !action.contains("Recipe", Tag.TAG_STRING) || !action.contains("Amount", Tag.TAG_INT)) {
            LOGGER.info("Recipe fill request refused locally: {}", player == null ? "no player" : token == 0 && owned(player.containerMenu)
                    ? "token already spent (waiting for the server's next state)" : ownership(player.containerMenu));
            return false;
        }
        ResourceLocation recipe = ResourceLocation.tryParse(action.getString("Recipe"));
        int amount = action.getInt("Amount");
        if (recipe == null || amount < 1) return false;
        long spent = token;
        token = 0;
        LOGGER.info("Recipe fill request sent: {} x{} on container {}", recipe, amount, player.containerMenu.containerId);
        PacketDistributor.sendToServer(new RecipeFillRequestPayload(player.containerMenu.containerId, spent, recipe, amount));
        return true;
    }
}
