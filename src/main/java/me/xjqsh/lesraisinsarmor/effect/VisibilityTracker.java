package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import me.xjqsh.lesraisinsarmor.init.ModAttachments;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tracks only wearers that currently have a stillness-dependent visibility rule. Horizontal
 * movement, pose changes, jumping, teleporting and losing the ability reset the timer. The timer is
 * a non-persistent attachment on the entity instance and never holds item or level references.
 */
public final class VisibilityTracker {
    private static final double MOVE_EPSILON_SQR = 1.0E-8D;

    private VisibilityTracker() {
    }

    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        WearerAbilities abilities = AbilityCache.get(entity);
        if (abilities.visibilityStillTicks() <= 0) {
            entity.removeData(ModAttachments.VISIBILITY_STATE);
            return;
        }
        Stillness previous = entity.getExistingDataOrNull(ModAttachments.VISIBILITY_STATE);
        if (previous == null || previous.crouching() != entity.isCrouching()
                || previous.sprinting() != entity.isSprinting()
                || previous.onGround() != entity.onGround()
                || previous.swimming() != entity.isSwimming()
                || previous.fallFlying() != entity.isFallFlying()
                || horizontalChanged(previous, entity.getX(), entity.getZ())) {
            entity.setData(ModAttachments.VISIBILITY_STATE,
                    new Stillness(entity.tickCount, entity.getX(), entity.getZ(),
                            entity.isCrouching(), entity.isSprinting(), entity.onGround(),
                            entity.isSwimming(), entity.isFallFlying()));
        }
    }

    public static int stillTicks(LivingEntity entity) {
        Stillness state = entity.getExistingDataOrNull(ModAttachments.VISIBILITY_STATE);
        if (state == null || state.sinceTick() == Stillness.NONE.sinceTick()) {
            return 0;
        }
        return Math.max(0, entity.tickCount - state.sinceTick());
    }

    public static void clear(LivingEntity entity) {
        entity.removeData(ModAttachments.VISIBILITY_STATE);
    }

    private static boolean horizontalChanged(Stillness previous, double x, double z) {
        double dx = previous.x() - x;
        double dz = previous.z() - z;
        return dx * dx + dz * dz > MOVE_EPSILON_SQR;
    }

    /**
     * Internal tracker payload. {@link #NONE} is a sentinel for an absent timer.
     */
    public record Stillness(int sinceTick, double x, double z, boolean crouching, boolean sprinting,
            boolean onGround, boolean swimming, boolean fallFlying) {
        public static final Stillness NONE = new Stillness(Integer.MAX_VALUE, 0.0D, 0.0D,
                false, false, false, false, false);
    }
}
