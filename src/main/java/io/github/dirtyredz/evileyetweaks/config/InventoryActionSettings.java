package io.github.dirtyredz.evileyetweaks.config;

import io.github.dirtyredz.evileyetweaks.inventory.actions.MenuDenyPolicy;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Inventory action switches: sorting, move-all transfers (with the menu deny list) and auto refill.
 * One record because the three actions share one snapshot and one consumer set; the spec still writes
 * three sections, {@code [sorting]}, {@code [transfer]} and {@code [refill]}, in that order.
 *
 * @param sorting     allow negotiated clients to request a server-validated sort
 * @param transfers   allow negotiated clients to request move-all transfers
 * @param deniedMenus exact menu ids or {@code namespace:*} patterns that never get inventory actions
 * @param autoRefill  allow negotiated clients to opt into hand refill and near-break tool swaps
 */
public record InventoryActionSettings(boolean sorting, boolean transfers, List<String> deniedMenus, boolean autoRefill) {
    public static final InventoryActionSettings DEFAULT = new InventoryActionSettings(true, true, MenuDenyPolicy.DEFAULT, true);

    public InventoryActionSettings {
        deniedMenus = List.copyOf(deniedMenus);
    }

    /** The {@code [sorting]}, {@code [transfer]} and {@code [refill]} sections of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue sorting;
        private final ModConfigSpec.BooleanValue transfers;
        private final ModConfigSpec.ConfigValue<List<? extends String>> deniedMenus;
        private final ModConfigSpec.BooleanValue autoRefill;

        Spec(ModConfigSpec.Builder builder) {
            InventoryActionSettings d = DEFAULT;
            builder.push("sorting");
            sorting = builder.define("enabled", d.sorting());
            builder.pop();
            builder.push("transfer");
            transfers = builder.define("enabled", d.transfers());
            deniedMenus = builder.defineListAllowEmpty("deniedMenus", d.deniedMenus(), () -> "example:menu",
                    value -> value instanceof String text && text.contains(":"));
            builder.pop();
            builder.push("refill");
            autoRefill = builder.comment("Allow negotiated clients to opt into hand refill and near-break tool swaps.")
                    .define("enabled", d.autoRefill());
            builder.pop();
        }

        InventoryActionSettings read() {
            return new InventoryActionSettings(sorting.get(), transfers.get(), List.copyOf(deniedMenus.get()), autoRefill.get());
        }
    }
}
