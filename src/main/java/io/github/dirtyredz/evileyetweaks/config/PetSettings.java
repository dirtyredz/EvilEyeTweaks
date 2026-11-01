package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Pet rules (Companion replacement). Defaults are Companion 6.3.0's, which are also the pack's values.
 *
 * @param dismountFallDistance     shoulder pets leave when the player has fallen farther than this
 * @param dismountDamageThreshold  shoulder pets leave when the player takes more damage than this in one hit
 * @param smartDismount            jumping in place (landing where the jump started) drops shoulder pets
 * @param dismountUnderWater       shoulder pets leave when the player's head is under water
 * @param dismountWhileFlying      shoulder pets leave during creative flight
 * @param dismountInWater          shoulder pets leave as soon as the player touches water
 * @param respawnTeleport          owned pets in the death dimension follow the player to the respawn point
 * @param followFailedTeleport     a pet that cannot keep up uses a safer teleport spot (behind the owner)
 * @param ownerNearbyRadius        owned pets only change dimension on their own with the owner this close; below 0 off
 * @param chunkUnloadTeleport      a following pet in a chunk that is unloading is moved to its owner first
 * @param portalMaxPets            most pets moved with a player through a portal; -1 = the maxEntityCramming game rule
 * @param portalTeleport           owned, following pets (and animals on the player's lead) come along through portals
 * @param logFailedTeleports       log a warning when a pet cannot be moved to its owner
 * @param alwaysTeleportHorses     tamed horses follow like pets
 * @param injuredHealthRatio       a pet at or below this share of its health is injured
 * @param injuredStopAttacking     injured pets stop attacking monsters and start no new fights
 * @param injuredTeleportToOwner   an injured pet that gets hurt moves behind its owner (once per 30 s)
 * @param sweepSparesPets          the owner's sweeping attacks skip the owner's own pets
 */
public record PetSettings(double dismountFallDistance, double dismountDamageThreshold, boolean smartDismount,
                          boolean dismountUnderWater, boolean dismountWhileFlying, boolean dismountInWater,
                          boolean respawnTeleport, boolean followFailedTeleport, double ownerNearbyRadius,
                          boolean chunkUnloadTeleport, int portalMaxPets, boolean portalTeleport, boolean logFailedTeleports,
                          boolean alwaysTeleportHorses, double injuredHealthRatio, boolean injuredStopAttacking,
                          boolean injuredTeleportToOwner, boolean sweepSparesPets) {
    public static final PetSettings DEFAULT = new PetSettings(4.0, 0.5, true, true, false, false,
            true, true, 3.0, true, -1, true, true, false, 0.2, true, true, true);

    /** The {@code [pets]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.DoubleValue dismountFallDistance;
        private final ModConfigSpec.DoubleValue dismountDamageThreshold;
        private final ModConfigSpec.BooleanValue smartDismount;
        private final ModConfigSpec.BooleanValue dismountUnderWater;
        private final ModConfigSpec.BooleanValue dismountWhileFlying;
        private final ModConfigSpec.BooleanValue dismountInWater;
        private final ModConfigSpec.BooleanValue respawnTeleport;
        private final ModConfigSpec.BooleanValue followFailedTeleport;
        private final ModConfigSpec.DoubleValue ownerNearbyRadius;
        private final ModConfigSpec.BooleanValue chunkUnloadTeleport;
        private final ModConfigSpec.IntValue portalMaxPets;
        private final ModConfigSpec.BooleanValue portalTeleport;
        private final ModConfigSpec.BooleanValue logFailedTeleports;
        private final ModConfigSpec.BooleanValue alwaysTeleportHorses;
        private final ModConfigSpec.DoubleValue injuredHealthRatio;
        private final ModConfigSpec.BooleanValue injuredStopAttacking;
        private final ModConfigSpec.BooleanValue injuredTeleportToOwner;
        private final ModConfigSpec.BooleanValue sweepSparesPets;

        Spec(ModConfigSpec.Builder builder) {
            PetSettings d = DEFAULT;
            builder.push("pets");
            builder.push("shoulder");
            dismountFallDistance = builder.comment("Shoulder pets leave when the player has fallen farther than this many blocks.")
                    .translation("evileye_tweaks.configuration.dismountFallDistance")
                    .defineInRange("dismountFallDistance", d.dismountFallDistance(), 0.0, 1024.0);
            dismountDamageThreshold = builder.comment("Shoulder pets leave when one hit does more damage than this.")
                    .translation("evileye_tweaks.configuration.dismountDamageThreshold")
                    .defineInRange("dismountDamageThreshold", d.dismountDamageThreshold(), 0.0, 1024.0);
            smartDismount = builder.comment("Jump in place to drop shoulder pets.")
                    .translation("evileye_tweaks.configuration.smartDismount")
                    .define("smartDismount", d.smartDismount());
            dismountUnderWater = builder.comment("Shoulder pets leave when the player's head goes under water.")
                    .translation("evileye_tweaks.configuration.dismountUnderWater")
                    .define("dismountUnderWater", d.dismountUnderWater());
            dismountWhileFlying = builder.comment("Shoulder pets leave during creative flight.")
                    .translation("evileye_tweaks.configuration.dismountWhileFlying")
                    .define("dismountWhileFlying", d.dismountWhileFlying());
            dismountInWater = builder.comment("Shoulder pets leave as soon as the player touches water.")
                    .translation("evileye_tweaks.configuration.dismountInWater")
                    .define("dismountInWater", d.dismountInWater());
            builder.pop();

            builder.push("follow");
            respawnTeleport = builder.comment("Owned pets in the dimension where the player died follow them to the respawn point.")
                    .translation("evileye_tweaks.configuration.respawnTeleport")
                    .define("respawnTeleport", d.respawnTeleport());
            followFailedTeleport = builder.comment("A pet that falls behind teleports to a safe spot behind or beside its owner.")
                    .translation("evileye_tweaks.configuration.followFailedTeleport")
                    .define("followFailedTeleport", d.followFailedTeleport());
            ownerNearbyRadius = builder.comment("Owned pets only use a portal on their own when the owner is this close (-1 = always).")
                    .translation("evileye_tweaks.configuration.ownerNearbyRadius")
                    .defineInRange("ownerNearbyRadius", d.ownerNearbyRadius(), -1.0, 1024.0);
            chunkUnloadTeleport = builder.comment("A following pet in a chunk that is about to unload is moved to its owner first.")
                    .translation("evileye_tweaks.configuration.chunkUnloadTeleport")
                    .define("chunkUnloadTeleport", d.chunkUnloadTeleport());
            portalMaxPets = builder.comment("Most pets that come along through a portal (-1 = the maxEntityCramming game rule).")
                    .translation("evileye_tweaks.configuration.portalMaxPets")
                    .defineInRange("portalMaxPets", d.portalMaxPets(), -1, 1024);
            portalTeleport = builder.comment("Owned, following pets and animals on the player's lead come along through portals.")
                    .translation("evileye_tweaks.configuration.portalTeleport")
                    .define("portalTeleport", d.portalTeleport());
            logFailedTeleports = builder.comment("Log a warning when a pet cannot be moved to its owner.")
                    .translation("evileye_tweaks.configuration.logFailedTeleports")
                    .define("logFailedTeleports", d.logFailedTeleports());
            alwaysTeleportHorses = builder.comment("Tamed horses follow their owner like pets.")
                    .translation("evileye_tweaks.configuration.alwaysTeleportHorses")
                    .define("alwaysTeleportHorses", d.alwaysTeleportHorses());
            builder.pop();

            builder.push("injured");
            injuredHealthRatio = builder.comment("A pet at or below this share of its maximum health is injured.")
                    .translation("evileye_tweaks.configuration.injuredHealthRatio")
                    .defineInRange("injuredHealthRatio", d.injuredHealthRatio(), 0.0, 1.0);
            injuredStopAttacking = builder.comment("Injured pets stop attacking monsters and start no new fights.")
                    .translation("evileye_tweaks.configuration.injuredStopAttacking")
                    .define("injuredStopAttacking", d.injuredStopAttacking());
            injuredTeleportToOwner = builder.comment("An injured pet that is hurt again moves behind its owner (at most every 30 s).")
                    .translation("evileye_tweaks.configuration.injuredTeleportToOwner")
                    .define("injuredTeleportToOwner", d.injuredTeleportToOwner());
            builder.pop();

            builder.push("combat");
            sweepSparesPets = builder.comment("The owner's sweeping attacks do not hit the owner's own pets.")
                    .translation("evileye_tweaks.configuration.sweepSparesPets")
                    .define("sweepSparesPets", d.sweepSparesPets());
            builder.pop();
            builder.pop();
        }

        PetSettings read() {
            return new PetSettings(dismountFallDistance.get(), dismountDamageThreshold.get(), smartDismount.get(),
                    dismountUnderWater.get(), dismountWhileFlying.get(), dismountInWater.get(), respawnTeleport.get(),
                    followFailedTeleport.get(), ownerNearbyRadius.get(), chunkUnloadTeleport.get(), portalMaxPets.get(),
                    portalTeleport.get(), logFailedTeleports.get(), alwaysTeleportHorses.get(), injuredHealthRatio.get(),
                    injuredStopAttacking.get(), injuredTeleportToOwner.get(), sweepSparesPets.get());
        }
    }
}
