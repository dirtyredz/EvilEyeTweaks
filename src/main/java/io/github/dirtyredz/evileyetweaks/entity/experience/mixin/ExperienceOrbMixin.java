package io.github.dirtyredz.evileyetweaks.entity.experience.mixin;

import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.experience.ClumpedOrb;
import io.github.dirtyredz.evileyetweaks.entity.experience.LegacyClumpsOrbData;
import io.github.dirtyredz.evileyetweaks.entity.experience.OrbPickup;
import io.github.dirtyredz.evileyetweaks.entity.experience.OrbValues;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Orb clumping: any two orbs merge (not only equal values in the same id group), awarded experience
 * joins any orb already at the spot, and a touch absorbs the whole clump. Merging stays on vanilla's own
 * cadence (each orb scans its 0.5-block surroundings once a second), so no extra searches are added.
 * Saving and loading run whether or not clumping is on, so clumps are never lost.
 */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin extends Entity implements ClumpedOrb {
    @Unique
    private static final String EVILEYE_TWEAKS$KEY = "evileye_tweaks:orb_values";

    @Shadow
    public int value;
    @Shadow
    private int count;
    @Shadow
    private int age;

    @Unique
    private OrbValues evileye_tweaks$values;

    protected ExperienceOrbMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    protected abstract int repairPlayerItems(ServerPlayer player, int value);

    @Override
    public OrbValues evileye_tweaks$values() {
        if (evileye_tweaks$values == null) {
            evileye_tweaks$values = OrbValues.of(value, count);
        }
        return evileye_tweaks$values;
    }

    @Override
    public void evileye_tweaks$setValues(OrbValues values) {
        evileye_tweaks$values = values;
        value = values.total();
        count = 1;
    }

    @Override
    public int evileye_tweaks$repair(ServerPlayer player, int orbValue) {
        return repairPlayerItems(player, orbValue);
    }

    @Unique
    private static boolean evileye_tweaks$enabled() {
        return TweaksConfig.experience().clumpOrbs();
    }

    @Inject(method = "canMerge(Lnet/minecraft/world/entity/ExperienceOrb;II)Z", at = @At("HEAD"), cancellable = true)
    private static void evileye_tweaks$mergeAnyValue(ExperienceOrb orb, int id, int orbValue, CallbackInfoReturnable<Boolean> cir) {
        if (evileye_tweaks$enabled()) {
            cir.setReturnValue(!orb.isRemoved());
        }
    }

    @Inject(method = "tryMergeToExisting", at = @At("HEAD"), cancellable = true)
    private static void evileye_tweaks$joinExisting(ServerLevel level, Vec3 pos, int orbValue, CallbackInfoReturnable<Boolean> cir) {
        if (!evileye_tweaks$enabled()) {
            return;
        }
        List<ExperienceOrb> near = level.getEntities(EntityTypeTest.forClass(ExperienceOrb.class),
                AABB.ofSize(pos, 1.0, 1.0, 1.0), orb -> !orb.isRemoved());
        if (near.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        ClumpedOrb target = (ClumpedOrb) near.getFirst();
        OrbValues values = target.evileye_tweaks$values();
        values.add(orbValue, 1);
        target.evileye_tweaks$setValues(values);
        ((ExperienceOrbMixin) (Object) target).age = 0;
        cir.setReturnValue(true);
    }

    @Inject(method = "merge", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$merge(ExperienceOrb other, CallbackInfo ci) {
        if (!evileye_tweaks$enabled()) {
            return;
        }
        ExperienceOrbMixin from = (ExperienceOrbMixin) (Object) other;
        OrbValues values = evileye_tweaks$values();
        values.absorb(from.evileye_tweaks$values());
        evileye_tweaks$setValues(values);
        from.evileye_tweaks$setValues(new OrbValues());
        age = Math.min(age, from.age);
        other.discard();
        ci.cancel();
    }

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void evileye_tweaks$absorb(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer && evileye_tweaks$enabled()) {
            OrbPickup.absorb((ExperienceOrb) (Object) this, serverPlayer);
            ci.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void evileye_tweaks$save(CompoundTag tag, CallbackInfo ci) {
        tag.putIntArray(EVILEYE_TWEAKS$KEY, evileye_tweaks$values().encode());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void evileye_tweaks$load(CompoundTag tag, CallbackInfo ci) {
        OrbValues loaded = tag.contains(EVILEYE_TWEAKS$KEY, Tag.TAG_INT_ARRAY)
                ? OrbValues.decode(tag.getIntArray(EVILEYE_TWEAKS$KEY))
                : LegacyClumpsOrbData.read(tag).orElse(null);
        evileye_tweaks$setValues(loaded == null || loaded.isEmpty() ? OrbValues.of(value, count) : loaded);
    }
}
