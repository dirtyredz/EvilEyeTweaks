package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.inventory.recipefill.planning.RecipeFillPlan;

import java.util.Locale;

/**
 * What became of one fill request, as the result payload and the client status sink report it. The ordinal is the wire
 * value and the lower-case name is the IMC value: append new values, never reorder or rename.
 */
public enum RecipeFillOutcome {
    FILLED, MISSING, NO_SPACE, LIMIT, BLOCKED,
    /** The token, menu, cursor or carried storage changed since the client's view; nothing was written. */
    STALE,
    /** The recipe or menu is not one a fill supports (or the final grid did not match the recipe). */
    UNSUPPORTED;

    public static RecipeFillOutcome of(RecipeFillPlan.Outcome outcome) {
        return switch (outcome) {
            case FILLED -> FILLED;
            case MISSING -> MISSING;
            case NO_SPACE -> NO_SPACE;
            case LIMIT -> LIMIT;
            case BLOCKED -> BLOCKED;
        };
    }

    /** The IMC value, e.g. {@code no_space}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
