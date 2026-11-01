package io.github.dirtyredz.evileyetweaks.inventory.crafting;

import io.github.dirtyredz.evileyetweaks.inventory.crafting.Compression.Scope;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Every crafting action a client may request. The wire and inter-mod name is {@link #id()} (lower case),
 * which Evil Eye Client sends as a plain string so the two mods never compile against each other.
 */
public enum CraftingAction {
    ROTATE, ROTATE_COUNTER_CLOCKWISE, BALANCE, SPREAD, CLEAR, FORCE_CLEAR,
    COMPRESS_ONE, COMPRESS_STACK, COMPRESS_ALL, DECOMPRESS_ONE, DECOMPRESS_STACK, DECOMPRESS_ALL,
    REFILL_LAST, REFILL_LAST_STACK, CRAFT_STACK;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The action named {@code id}, or {@code null}. */
    @Nullable
    public static CraftingAction byId(String id) {
        for (CraftingAction action : values()) {
            if (action.id().equals(id)) {
                return action;
            }
        }
        return null;
    }

    /** Acts on the hovered slot's item rather than the grid. */
    public boolean usesHoveredItem() {
        return compression() != null;
    }

    boolean decompresses() {
        return this == DECOMPRESS_ONE || this == DECOMPRESS_STACK || this == DECOMPRESS_ALL;
    }

    @Nullable
    Scope compression() {
        return switch (this) {
            case COMPRESS_ONE, DECOMPRESS_ONE -> Scope.ONE;
            case COMPRESS_STACK, DECOMPRESS_STACK -> Scope.STACK;
            case COMPRESS_ALL, DECOMPRESS_ALL -> Scope.ALL;
            default -> null;
        };
    }
}
