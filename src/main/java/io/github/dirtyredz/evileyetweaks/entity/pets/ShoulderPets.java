package io.github.dirtyredz.evileyetweaks.entity.pets;

import io.github.dirtyredz.evileyetweaks.config.PetSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.pets.mixin.PlayerShoulderAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shoulder pets stay on longer (Companion): vanilla drops them on any fall, any water, any hit and in
 * creative flight ({@code mixin/PlayerShoulderMixin} stops that); here they leave only on a long fall, a
 * real hit, with the head under water, while sleeping or in powder snow, or when the player jumps in
 * place. Checked only for players carrying a shoulder pet.
 */
public final class ShoulderPets {
    private static final Map<UUID, Vec3> JUMPED_FROM = new ConcurrentHashMap<>();

    private ShoulderPets() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, ShoulderPets::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingIncomingDamageEvent.class, ShoulderPets::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(LivingEvent.LivingJumpEvent.class, ShoulderPets::onJump);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> JUMPED_FROM.remove(event.getEntity().getUUID()));
    }

    /** True when a player has a shoulder pet. */
    public static boolean carries(Player player) {
        return !player.getShoulderEntityLeft().isEmpty() || !player.getShoulderEntityRight().isEmpty();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !carries(player)) {
            return;
        }
        PetSettings settings = TweaksConfig.pets();
        if (PetRules.dismountThisTick(settings, player.isSleeping() || player.isInPowderSnow, player.isInWater(),
                player.isUnderWater(), player.fallDistance, player.getAbilities().flying)) {
            dismount(player);
            return;
        }
        Vec3 jumpedFrom = JUMPED_FROM.get(player.getUUID());
        if (jumpedFrom != null && player.onGround()) {
            JUMPED_FROM.remove(player.getUUID());
            if (settings.smartDismount() && samePlace(jumpedFrom, player.position())) {
                dismount(player);
            }
        }
    }

    private static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && carries(player)) {
            JUMPED_FROM.put(player.getUUID(), player.position());
        }
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && carries(player)
                && PetRules.dismountOnHit(TweaksConfig.pets(), event.getAmount())) {
            dismount(player);
        }
    }

    static boolean samePlace(Vec3 a, Vec3 b) {
        return Mth.equal(a.x, b.x) && Mth.equal(a.y, b.y) && Mth.equal(a.z, b.z);
    }

    private static void dismount(ServerPlayer player) {
        ((PlayerShoulderAccessor) player).evileye_tweaks$removeEntitiesOnShoulder();
    }
}
