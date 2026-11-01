package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Set;

/**
 * Despawn rules (Let Me Despawn replacement). Defaults are the pack's Let Me Despawn 1.26.10.2 values.
 *
 * @param pickupsKeepMobs       vanilla rule: picking up an item makes a mob persistent. When false, it no
 *                              longer does, and what the mob picked up drops when it despawns
 * @param keepPickupPersistence entity type ids that still become persistent on pick-up
 * @param persistenceEnablers   item ids that keep a mob from despawning while it holds one it picked up
 * @param spawnerDespawn        mobs from monster spawners stay despawnable when something makes them persistent
 * @param trialSpawnerDespawn   mobs from trial spawners are not made persistent and despawn once released
 */
public record DespawnSettings(boolean pickupsKeepMobs, Set<String> keepPickupPersistence, Set<String> persistenceEnablers,
                              boolean spawnerDespawn, boolean trialSpawnerDespawn) {
    public static final DespawnSettings DEFAULT = new DespawnSettings(false, Set.of("corpse:corpse"), Set.of(), true, true);

    public DespawnSettings {
        keepPickupPersistence = Set.copyOf(keepPickupPersistence);
        persistenceEnablers = Set.copyOf(persistenceEnablers);
    }

    /** The {@code [despawn]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue pickupsKeepMobs;
        private final ModConfigSpec.ConfigValue<List<? extends String>> keepPickupPersistence;
        private final ModConfigSpec.ConfigValue<List<? extends String>> persistenceEnablers;
        private final ModConfigSpec.BooleanValue spawnerDespawn;
        private final ModConfigSpec.BooleanValue trialSpawnerDespawn;

        Spec(ModConfigSpec.Builder builder) {
            builder.push("despawn");
            pickupsKeepMobs = builder
                    .comment("Vanilla: a mob that picks up an item never despawns. False lets it despawn; whatever it",
                            "picked up (and an enderman's carried block) drops where it despawns.")
                    .translation("evileye_tweaks.configuration.pickupsKeepMobs")
                    .define("pickupsKeepMobs", DEFAULT.pickupsKeepMobs());
            keepPickupPersistence = builder
                    .comment("Entity ids that still become persistent when they pick something up.")
                    .translation("evileye_tweaks.configuration.keepPickupPersistence")
                    .defineListAllowEmpty("keepPickupPersistence", List.copyOf(DEFAULT.keepPickupPersistence()),
                            () -> "corpse:corpse", value -> value instanceof String s && s.contains(":"));
            persistenceEnablers = builder
                    .comment("Item ids that keep a mob from despawning while it holds or wears one it picked up.")
                    .translation("evileye_tweaks.configuration.persistenceEnablers")
                    .defineListAllowEmpty("persistenceEnablers", List.of(), () -> "minecraft:diamond",
                            value -> value instanceof String s && s.contains(":"));
            spawnerDespawn = builder
                    .comment("Mobs from monster spawners (block or minecart) despawn normally even when something later",
                            "tries to make them persistent. A name tag still keeps them.")
                    .translation("evileye_tweaks.configuration.spawnerDespawn")
                    .define("spawnerDespawn", DEFAULT.spawnerDespawn());
            trialSpawnerDespawn = builder
                    .comment("Mobs from trial spawners are not made persistent; they despawn once their trial spawner",
                            "no longer counts them.")
                    .translation("evileye_tweaks.configuration.trialSpawnerDespawn")
                    .define("trialSpawnerDespawn", DEFAULT.trialSpawnerDespawn());
            builder.pop();
        }

        DespawnSettings read() {
            return new DespawnSettings(pickupsKeepMobs.get(), strip(keepPickupPersistence.get()), strip(persistenceEnablers.get()),
                    spawnerDespawn.get(), trialSpawnerDespawn.get());
        }

        private static Set<String> strip(List<? extends String> values) {
            return Set.copyOf(values.stream().map(String::strip).toList());
        }
    }
}
