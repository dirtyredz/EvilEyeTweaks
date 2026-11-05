package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validated door-sync switches. Defaults match Double Doors 7.5: doors on, fence gates and trapdoors off,
 * recursive chaining on, chain radius 10, empty blacklist.
 *
 * @param doors      sync {@code DoorBlock}s
 * @param fenceGates sync {@code FenceGateBlock}s
 * @param trapdoors  sync {@code TrapDoorBlock}s
 * @param recursive  follow chains of matching blocks rather than only the seed's direct neighbours
 * @param radius     chained blocks must be strictly closer than this (Euclidean) to the seed
 * @param blacklist  block registry ids ({@code namespace:path}) that never sync
 */
public record DoorSettings(boolean doors, boolean fenceGates, boolean trapdoors, boolean recursive, int radius,
                           Set<String> blacklist) {
    public static final int MIN_RADIUS = 1;
    public static final int MAX_RADIUS = 64;
    public static final DoorSettings DEFAULT = new DoorSettings(true, false, false, true, 10, Set.of());

    public DoorSettings {
        if (radius < MIN_RADIUS || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("radius out of range: " + radius);
        }
        blacklist = Set.copyOf(blacklist);
    }

    public DoorSettings withFenceGates(boolean enabled) {
        return new DoorSettings(doors, enabled, trapdoors, recursive, radius, blacklist);
    }

    public DoorSettings withTrapdoors(boolean enabled) {
        return new DoorSettings(doors, fenceGates, enabled, recursive, radius, blacklist);
    }

    public DoorSettings withRecursive(boolean enabled) {
        return new DoorSettings(doors, fenceGates, trapdoors, enabled, radius, blacklist);
    }

    public DoorSettings withBlacklist(Set<String> ids) {
        return new DoorSettings(doors, fenceGates, trapdoors, recursive, radius, ids);
    }

    /** The {@code [doors]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue doors;
        private final ModConfigSpec.BooleanValue fenceGates;
        private final ModConfigSpec.BooleanValue trapdoors;
        private final ModConfigSpec.BooleanValue recursive;
        private final ModConfigSpec.IntValue radius;
        private final ModConfigSpec.ConfigValue<List<? extends String>> blacklist;

        Spec(ModConfigSpec.Builder builder) {
            DoorSettings d = DEFAULT;
            builder.push("doors");
            doors = builder
                    .comment("Opening or closing a door also opens or closes matching doors beside it.")
                    .translation("evileye_tweaks.configuration.enableDoors")
                    .define("enableDoors", d.doors());
            fenceGates = builder
                    .comment("Fence gates of the same kind open together (only gates parallel or opposite to the one used change).")
                    .translation("evileye_tweaks.configuration.enableFenceGates")
                    .define("enableFenceGates", d.fenceGates());
            trapdoors = builder
                    .comment("Trapdoors of the same kind open together.")
                    .translation("evileye_tweaks.configuration.enableTrapdoors")
                    .define("enableTrapdoors", d.trapdoors());
            recursive = builder
                    .comment("Follow chains of touching matching blocks instead of only the direct neighbours.")
                    .translation("evileye_tweaks.configuration.enableRecursiveOpening")
                    .define("enableRecursiveOpening", d.recursive());
            radius = builder
                    .comment("Chained blocks must be closer than this many blocks to the one used.")
                    .translation("evileye_tweaks.configuration.recursiveOpeningMaxBlocksDistance")
                    .defineInRange("recursiveOpeningMaxBlocksDistance", d.radius(), MIN_RADIUS, MAX_RADIUS);
            blacklist = builder
                    .comment("Block ids (namespace:path) that never sync.")
                    .translation("evileye_tweaks.configuration.doorBlockBlacklist")
                    .defineListAllowEmpty("doorBlockBlacklist", List.of(), () -> "minecraft:oak_door",
                            value -> value instanceof String s && s.contains(":"));
            builder.pop();
        }

        DoorSettings read() {
            Set<String> ids = new HashSet<>();
            for (String id : blacklist.get()) {
                ids.add(id.strip());
            }
            return new DoorSettings(doors.get(), fenceGates.get(), trapdoors.get(), recursive.get(), radius.get(), ids);
        }
    }
}
