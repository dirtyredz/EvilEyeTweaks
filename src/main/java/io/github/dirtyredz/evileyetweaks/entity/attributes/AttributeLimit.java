package io.github.dirtyredz.evileyetweaks.entity.attributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One attribute range override, parsed from {@code namespace:path=min,max}. Pure: no game state.
 *
 * @param id  attribute registry id
 * @param min new minimum
 * @param max new maximum, strictly greater than {@code min}
 */
public record AttributeLimit(String id, double min, double max) {
    public AttributeLimit {
        if (!(min < max) || Double.isNaN(min) || Double.isNaN(max)) {
            throw new IllegalArgumentException("minimum must be below maximum: " + id + " " + min + ".." + max);
        }
    }

    /** Parses one entry; throws {@link IllegalArgumentException} with the offending text on any error. */
    public static AttributeLimit parse(String entry) {
        int eq = entry.indexOf('=');
        if (eq <= 0) {
            throw new IllegalArgumentException("expected namespace:path=min,max: " + entry);
        }
        String id = entry.substring(0, eq).strip();
        String[] range = entry.substring(eq + 1).split(",");
        if (!id.contains(":") || range.length != 2) {
            throw new IllegalArgumentException("expected namespace:path=min,max: " + entry);
        }
        try {
            return new AttributeLimit(id, Double.parseDouble(range[0].strip()), Double.parseDouble(range[1].strip()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not a number in " + entry, e);
        }
    }

    /**
     * Parses every entry, keeping the last entry for a repeated id. Invalid entries are reported through
     * {@code errors} and skipped, so one typo does not drop the other limits.
     */
    public static List<AttributeLimit> parseAll(List<String> entries, List<String> errors) {
        Map<String, AttributeLimit> byId = new LinkedHashMap<>();
        for (String entry : entries) {
            try {
                AttributeLimit limit = parse(entry);
                byId.put(limit.id(), limit);
            } catch (IllegalArgumentException e) {
                errors.add(e.getMessage());
            }
        }
        return new ArrayList<>(byId.values());
    }
}
