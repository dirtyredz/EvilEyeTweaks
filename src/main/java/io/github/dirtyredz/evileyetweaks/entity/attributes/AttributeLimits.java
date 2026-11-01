package io.github.dirtyredz.evileyetweaks.entity.attributes;

import com.mojang.logging.LogUtils;
import io.github.dirtyredz.evileyetweaks.entity.attributes.mixin.RangedAttributeAccessor;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Widens attribute ranges once, during common setup on both sides, before any world or entity is
 * loaded, so saved values above vanilla limits are never clamped. No entity tick work.
 */
public final class AttributeLimits {
    private static final Logger LOG = LogUtils.getLogger();

    private AttributeLimits() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(AttributeLimits::applyConfigured));
    }

    /** Applies the configured limits; returns how many attributes changed. */
    public static int applyConfigured() {
        List<String> errors = new ArrayList<>();
        List<AttributeLimit> limits = AttributeLimit.parseAll(TweaksConfig.attributes().limits(), errors);
        errors.forEach(error -> LOG.error("Ignoring attribute limit: {}", error));
        int changed = 0;
        for (AttributeLimit limit : limits) {
            if (apply(limit)) {
                changed++;
            }
        }
        return changed;
    }

    private static boolean apply(AttributeLimit limit) {
        ResourceLocation id = ResourceLocation.tryParse(limit.id());
        Attribute attribute = id == null ? null : BuiltInRegistries.ATTRIBUTE.get(id);
        if (attribute == null) {
            LOG.warn("Ignoring attribute limit for unknown attribute {}", limit.id());
            return false;
        }
        if (!(attribute instanceof RangedAttribute ranged)) {
            LOG.warn("Ignoring attribute limit for {}: it has no range", limit.id());
            return false;
        }
        if (ranged.getMinValue() == limit.min() && ranged.getMaxValue() == limit.max()) {
            return false;
        }
        LOG.info("Attribute {} range {}..{} -> {}..{}", limit.id(), ranged.getMinValue(), ranged.getMaxValue(),
                limit.min(), limit.max());
        RangedAttributeAccessor access = (RangedAttributeAccessor) ranged;
        access.evileye_tweaks$setMinValue(limit.min());
        access.evileye_tweaks$setMaxValue(limit.max());
        return true;
    }
}
