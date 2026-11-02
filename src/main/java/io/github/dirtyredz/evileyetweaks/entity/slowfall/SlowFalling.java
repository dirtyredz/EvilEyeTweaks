package io.github.dirtyredz.evileyetweaks.entity.slowfall;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * Slow Falling threshold. Vanilla resets {@code fallDistance} every tick while the effect is active and
 * floats the player from the first tick. For players, the mixin stops that reset and applies the reduced
 * gravity only once the real fall distance passes the configured drop; this class keeps fall damage
 * cancelled for as long as the effect lasts, so a drop that began before the float engaged is still harmless.
 */
public final class SlowFalling {
    private SlowFalling() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingFallEvent.class, SlowFalling::onFall);
    }

    /** Players are the scope; mobs and other entities keep vanilla Slow Falling. */
    public static boolean appliesTo(LivingEntity entity) {
        return entity instanceof Player;
    }

    /** True when the reduced gravity should apply to this player now (the effect itself is checked by vanilla). */
    public static boolean floating(LivingEntity entity) {
        return SlowFallPolicy.engaged(entity.fallDistance, io.github.dirtyredz.evileyetweaks.config.EffectiveTweaksSettings.slowFall(entity.level()));
    }

    private static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (appliesTo(entity) && entity.hasEffect(MobEffects.SLOW_FALLING)) {
            event.setCanceled(true);
        }
    }
}
