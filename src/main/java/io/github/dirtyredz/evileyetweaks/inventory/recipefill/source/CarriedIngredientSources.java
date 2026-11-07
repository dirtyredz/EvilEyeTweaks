package io.github.dirtyredz.evileyetweaks.inventory.recipefill.source;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The recipe fill's port to carried storage. Storage adapters register a {@link Provider} at startup behind their
 * loader gate ({@code integration.storage.StorageIntegrations}); this package imports nothing from them. Providers are
 * asked in priority order (lower first: the backpack before the Ender Pouch), which is also the withdrawal order.
 */
public final class CarriedIngredientSources {
    /** Withdrawal priority of the Sophisticated backpack. */
    public static final int BACKPACK = 100;
    /** Withdrawal priority of the Ender Pouch. */
    public static final int POUCH = 200;

    /** Binds one source for {@code player}, or null when the player carries none that may be used. */
    @FunctionalInterface
    public interface Provider {
        CarriedIngredientSource bind(ServerPlayer player);
    }

    private record Registered(int priority, String id, Provider provider) {
    }

    private static final List<Registered> PROVIDERS = new CopyOnWriteArrayList<>();

    private CarriedIngredientSources() {
    }

    /** Registers (or replaces, by id) a provider. */
    public static void register(String id, int priority, Provider provider) {
        PROVIDERS.removeIf(registered -> registered.id().equals(id));
        PROVIDERS.add(new Registered(priority, id, provider));
        PROVIDERS.sort(Comparator.comparingInt(Registered::priority));
    }

    /** Removes a provider; used by GameTests that install a test source. */
    public static void unregister(String id) {
        PROVIDERS.removeIf(registered -> registered.id().equals(id));
    }

    /**
     * Every source the player carries now, in withdrawal order, with physical aliases removed: two providers that
     * resolve to the same backing contribute it once (the first wins).
     */
    public static List<CarriedIngredientSource> bind(ServerPlayer player) {
        List<CarriedIngredientSource> sources = new ArrayList<>();
        List<Object> backings = new ArrayList<>();
        for (Registered registered : PROVIDERS) {
            CarriedIngredientSource source = registered.provider().bind(player);
            if (source == null) continue;
            Object backing = source.backing();
            if (backings.stream().anyMatch(seen -> seen == backing)) continue;
            backings.add(backing);
            sources.add(source);
        }
        return sources;
    }
}
