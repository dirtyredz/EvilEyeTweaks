package io.github.dirtyredz.evileyetweaks.entity.pets.mixin;

import io.github.dirtyredz.evileyetweaks.entity.pets.ChunkUnloadRescue;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Right before the entity manager unloads chunks, hands the entities of those chunks (and only those) to
 * {@link ChunkUnloadRescue}. Nothing runs on ticks with no chunk waiting to unload.
 */
@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerMixin<T extends EntityAccess> {
    @Shadow
    @Final
    private LongSet chunksToUnload;
    @Shadow
    @Final
    private Long2ObjectMap<Visibility> chunkVisibility;
    @Shadow
    @Final
    EntitySectionStorage<T> sectionStorage;

    @Shadow
    public abstract boolean areEntitiesLoaded(long chunk);

    @Inject(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/entity/PersistentEntitySectionManager;processUnloads()V"))
    private void evileye_tweaks$rescuePets(CallbackInfo ci) {
        if (chunksToUnload.isEmpty() || !ChunkUnloadRescue.enabled()) {
            return;
        }
        List<T> leaving = new ArrayList<>();
        for (long chunk : chunksToUnload.toLongArray()) {
            if (chunkVisibility.get(chunk) == Visibility.HIDDEN && areEntitiesLoaded(chunk)) {
                sectionStorage.getExistingSectionsInChunk(chunk).flatMap(EntitySection::getEntities).forEach(leaving::add);
            }
        }
        leaving.forEach(ChunkUnloadRescue::beforeUnload);
    }
}
