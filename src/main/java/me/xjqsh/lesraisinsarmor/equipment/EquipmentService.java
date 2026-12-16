package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.VisibilityTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The single refresh entry point for equipment-derived effects. Login, respawn, dimension change,
 * command commits, datapack reload and the staggered 10-tick check all call {@link #refresh}.
 * Only entity types in {@code lrarmor:equipment_wearers} receive this mod's passive effects.
 */
public final class EquipmentService {
    private static final int MAX_LOGGED_PROBLEMS = 512;
    private static final Set<String> LOGGED_PROBLEMS = new LinkedHashSet<>();

    private EquipmentService() {
    }

    public static EquipmentDefinitions definitions(Level level) {
        return new MinecraftEquipmentDefinitions(level.registryAccess());
    }

    public static EquipmentSnapshot snapshot(LivingEntity entity) {
        return EquipmentResolver.resolve(LivingEquipmentReader.read(entity), definitions(entity.level()));
    }

    public static EffectResolver.Resolution resolve(LivingEntity entity) {
        EquipmentSnapshot snapshot = snapshot(entity);
        logProblems(snapshot.problems());
        EffectResolver.Resolution resolution = EffectResolver.resolve(snapshot, EffectResolver.Options.current());
        logProblems(resolution.problems());
        return resolution;
    }

    public static void refresh(LivingEntity entity) {
        if (entity.level().isClientSide() || !WearerTags.isWearer(entity)) {
            return;
        }
        EffectResolver.Resolution resolution = resolve(entity);
        AttributeEffectManager.apply(entity, resolution.contributions());
    }

    /**
     * Transactional entry for equipment this mod just committed. The derived ability cache is
     * cleared before the synchronous attribute refresh so the next ability read sees the new
     * equipment instead of waiting for the server equipment-change event or the cache TTL. The
     * stillness tracker is intentionally left to the subsequent equipment-change notification, so
     * the commit does not add a second timer reset.
     */
    public static void commitEquipmentChange(LivingEntity entity) {
        if (entity.level().isClientSide() || !WearerTags.isWearer(entity)) {
            return;
        }
        AbilityCache.clear(entity);
        refresh(entity);
    }

    /** Lightweight invalidation reused by equipment-change notifications and rule changes. */
    public static void invalidateDerived(LivingEntity entity) {
        AbilityCache.clear(entity);
        VisibilityTracker.clear(entity);
    }

    public static void clear(LivingEntity entity) {
        clearRuntimeState(entity);
    }

    /**
     * Applies changed effect switches without the datapack repair path: derived state is dropped,
     * dynamic attributes are diffed against the new rules and, only when the armor attribute switch
     * changed, base item attributes of wearers are repaired.
     */
    public static void refreshAfterRuleChange(MinecraftServer server, boolean repairBaseAttributes) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && WearerTags.isWearer(living)) {
                    invalidateDerived(living);
                    if (repairBaseAttributes) {
                        BaseAttributeSync.repair(living);
                    }
                    refresh(living);
                }
            }
        }
    }

    public static void clearAll() {
        // Runtime state lives on the entity instances themselves. A stopped server or a
        // disconnected client discards those instances, so there is no global map to clear.
        LOGGED_PROBLEMS.clear();
    }

    public static void reloadAll(MinecraftServer server) {
        LOGGED_PROBLEMS.clear();
        EffectTypes.clearCache();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living) {
                    clearRuntimeState(living);
                    if (WearerTags.isWearer(living)) {
                        BaseAttributeSync.repair(living);
                        refresh(living);
                    }
                }
            }
        }
    }

    private static void clearRuntimeState(LivingEntity entity) {
        AttributeEffectManager.clear(entity);
        invalidateDerived(entity);
    }

    public static void logProblems(List<String> problems) {
        for (String problem : problems) {
            if (LOGGED_PROBLEMS.size() >= MAX_LOGGED_PROBLEMS) {
                LOGGED_PROBLEMS.clear();
            }
            if (LOGGED_PROBLEMS.add(problem)) {
                LesRaisinsArmor.LOGGER.warn("Equipment effect: {}", problem);
            }
        }
    }
}
