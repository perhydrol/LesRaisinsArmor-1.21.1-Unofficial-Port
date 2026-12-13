package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tracks only wearers that currently have a stillness-dependent visibility rule. Horizontal
 * movement, pose changes, jumping, teleporting and losing the ability reset the timer. Entries are
 * weakly keyed by entity instance and never hold item or level references.
 */
public final class VisibilityTracker {
    private static final double MOVE_EPSILON_SQR = 1.0E-8D;
    private static final Map<LivingEntity, Stillness> STATES = new WeakHashMap<>();

    private VisibilityTracker() {
    }

    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        WearerAbilities abilities = AbilityCache.get(entity);
        if (abilities.visibilityStillTicks() <= 0) {
            STATES.remove(entity);
            return;
        }
        Stillness previous = STATES.get(entity);
        if (previous == null || previous.crouching != entity.isCrouching()
                || previous.sprinting != entity.isSprinting()
                || previous.onGround != entity.onGround()
                || previous.swimming != entity.isSwimming()
                || previous.fallFlying != entity.isFallFlying()
                || horizontalChanged(previous, entity.getX(), entity.getZ())) {
            STATES.put(entity, new Stillness(entity.tickCount, entity.getX(), entity.getZ(),
                    entity.isCrouching(), entity.isSprinting(), entity.onGround(),
                    entity.isSwimming(), entity.isFallFlying()));
        }
    }

    public static int stillTicks(LivingEntity entity) {
        Stillness state = STATES.get(entity);
        return state == null ? 0 : Math.max(0, entity.tickCount - state.sinceTick);
    }

    public static void clear(LivingEntity entity) {
        STATES.remove(entity);
    }

    public static void clearAll() {
        STATES.clear();
    }

    private static boolean horizontalChanged(Stillness previous, double x, double z) {
        double dx = previous.x - x;
        double dz = previous.z - z;
        return dx * dx + dz * dz > MOVE_EPSILON_SQR;
    }

    private record Stillness(int sinceTick, double x, double z, boolean crouching, boolean sprinting,
            boolean onGround, boolean swimming, boolean fallFlying) {
    }
}
