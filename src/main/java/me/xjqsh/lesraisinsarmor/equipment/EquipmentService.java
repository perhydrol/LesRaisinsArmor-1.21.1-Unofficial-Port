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

    public static void clear(LivingEntity entity) {
        AttributeEffectManager.clear(entity);
        AbilityCache.clear(entity);
        VisibilityTracker.clear(entity);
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
                    AttributeEffectManager.clear(living);
                    AbilityCache.clear(living);
                    VisibilityTracker.clear(living);
                    if (WearerTags.isWearer(living)) {
                        BaseAttributeSync.repair(living);
                        refresh(living);
                    }
                }
            }
        }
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
