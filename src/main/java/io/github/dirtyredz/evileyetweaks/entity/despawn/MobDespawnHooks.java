package io.github.dirtyredz.evileyetweaks.entity.despawn;

import io.github.dirtyredz.evileyetweaks.config.DespawnSettings;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.entity.despawn.mixin.TrialSpawnerDataAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The game side of the despawn rules. Everything runs at a mob's own lifecycle decisions (equipping,
 * a persistence request, its despawn check, its spawn); there is no sweep over entities.
 */
public final class MobDespawnHooks {
    private MobDespawnHooks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FinalizeSpawnEvent.class, MobDespawnHooks::onFinalizeSpawn);
    }

    private static DespawnSettings settings() {
        return TweaksConfig.despawn();
    }

    /** Spawner and trial-spawner mobs are marked when they are finalized (NeoForge fires this for every spawner spawn). */
    static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        DespawnRecord record = ((DespawnState) event.getEntity()).evileye_tweaks$despawn();
        switch (event.getSpawnType()) {
            case SPAWNER -> record.markFromSpawner();
            case TRIAL_SPAWNER -> {
                BlockPos spawner = event.getSpawner() == null ? null
                        : event.getSpawner().left().map(BlockEntity::getBlockPos).orElse(null);
                record.markFromTrialSpawner(spawner);
            }
            default -> {
            }
        }
    }

    /**
     * After a mob put a picked-up item in {@code slot}: remember the slot, then keep the persistence it had
     * before unless the rules say pick-ups still make it persistent.
     */
    public static void onItemEquipped(Mob mob, EquipmentSlot slot, boolean wasPersistent) {
        DespawnSettings settings = settings();
        if (settings.pickupsKeepMobs() || mob.getItemBySlot(slot).isEmpty()) {
            return;
        }
        DespawnState state = (DespawnState) mob;
        state.evileye_tweaks$despawn().markPicked(slot);
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        state.evileye_tweaks$forcePersistence(wasPersistent
                || DespawnRules.pickupMakesPersistent(settings, typeId, mob.hasCustomName()));
    }

    /** Whether a {@code setPersistenceRequired()} call on this mob is ignored. */
    public static boolean ignorePersistenceRequest(Mob mob) {
        DespawnRecord record = ((DespawnState) mob).evileye_tweaks$despawn();
        return DespawnRules.ignorePersistenceRequest(settings(), mob.hasCustomName(), record.fromTrialSpawner(),
                record.fromSpawner());
    }

    /** Whether an enderman's carried block should stop it despawning (vanilla) or not. */
    public static boolean carriedBlockKeepsEnderman() {
        return settings().pickupsKeepMobs();
    }

    /**
     * Right before vanilla discards a mob for being far away or idle: true to keep it this time (its trial
     * spawner still counts it, or it holds a persistence enabler), otherwise its picked-up equipment and an
     * enderman's carried block drop and the despawn goes ahead.
     */
    public static boolean keepOnDespawn(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        DespawnRecord record = ((DespawnState) mob).evileye_tweaks$despawn();
        if (isCountedByTrialSpawner(level, mob, record) || holdsPersistenceEnabler(mob, record)) {
            return true;
        }
        dropOnDespawn(mob, record);
        return false;
    }

    private static boolean isCountedByTrialSpawner(ServerLevel level, Mob mob, DespawnRecord record) {
        if (!record.fromTrialSpawner() || record.releasedByTrialSpawner()) {
            return false;
        }
        BlockPos pos = record.trialSpawner();
        if (pos != null && !level.isLoaded(pos)) {
            return true;
        }
        if (pos != null && level.getBlockEntity(pos) instanceof TrialSpawnerBlockEntity spawner
                && ((TrialSpawnerDataAccessor) spawner.getTrialSpawner().getData()).evileye_tweaks$currentMobs().contains(mob.getUUID())) {
            return true;
        }
        record.releaseFromTrialSpawner();
        return false;
    }

    private static boolean holdsPersistenceEnabler(Mob mob, DespawnRecord record) {
        if (!record.hasPicked() || settings().persistenceEnablers().isEmpty()) {
            return false;
        }
        List<String> held = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (record.isPicked(slot) && !stack.isEmpty()) {
                held.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
        }
        return DespawnRules.holdsPersistenceEnabler(settings(), held);
    }

    private static void dropOnDespawn(Mob mob, DespawnRecord record) {
        if (record.hasPicked()) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (!record.isPicked(slot)) {
                    continue;
                }
                ItemStack stack = mob.getItemBySlot(slot);
                if (!stack.isEmpty() && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                    mob.spawnAtLocation(stack);
                }
                mob.setItemSlot(slot, ItemStack.EMPTY);
                record.clearPicked(slot);
            }
        }
        if (mob instanceof EnderMan enderman && !carriedBlockKeepsEnderman()) {
            BlockState carried = enderman.getCarriedBlock();
            if (carried != null) {
                ItemStack block = new ItemStack(carried.getBlock().asItem());
                if (!block.isEmpty()) {
                    enderman.spawnAtLocation(block);
                }
                enderman.setCarriedBlock(null);
            }
        }
    }
}
