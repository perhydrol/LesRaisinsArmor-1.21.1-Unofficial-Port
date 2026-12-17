package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.AttributeEffectManager;
import me.xjqsh.lesraisinsarmor.equipment.BaseAttributeSync;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import me.xjqsh.lesraisinsarmor.runtime.VisibilityTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Lifecycle coordinator for equipment-derived runtime state. It is the only layer that combines
 * attribute cleanup, ability cache cleanup and stillness tracking cleanup; lower layers keep their
 * own primitive clear methods and neither {@link EquipmentService} nor the effect model imports the
 * runtime rules.
 */
public final class EquipmentLifecycle {
    private EquipmentLifecycle() {
    }

    /** Equipment this mod just committed: clear derived abilities, then refresh attributes. */
    public static void commitEquipmentChange(LivingEntity entity) {
        if (entity.level().isClientSide() || !WearerTags.isWearer(entity)) {
            return;
        }
        AbilityCache.clear(entity);
        EquipmentService.refresh(entity);
    }

    /** Lightweight invalidation reused by equipment-change notifications and rule changes. */
    public static void invalidateDerived(LivingEntity entity) {
        AbilityCache.clear(entity);
        VisibilityTracker.clear(entity);
    }

    public static void clear(LivingEntity entity) {
        AttributeEffectManager.clear(entity);
        invalidateDerived(entity);
    }

    public static void clearAll() {
        EquipmentService.clearAll();
    }

    public static void reloadAll(MinecraftServer server) {
        EquipmentService.clearAll();
        EffectTypes.clearCache();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living) {
                    clear(living);
                    BaseAttributeSync.repair(living);
                    if (WearerTags.isWearer(living)) {
                        EquipmentService.refresh(living);
                    }
                }
            }
        }
    }

    /**
     * Applies changed effect switches without the datapack repair path: derived state is dropped,
     * dynamic attributes are diffed against the new rules and, only when the armor attribute switch
     * changed, base item attributes of wearers are repaired.
     */
    public static void refreshAfterRuleChange(MinecraftServer server, boolean repairBaseAttributes) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof LivingEntity living)) {
                    continue;
                }
                if (repairBaseAttributes) {
                    BaseAttributeSync.repair(living);
                }
                if (WearerTags.isWearer(living)) {
                    invalidateDerived(living);
                    EquipmentService.refresh(living);
                }
            }
        }
    }
}
