package me.xjqsh.lesraisinsarmor.runtime;

import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Client and server prediction use the same synchronized equipment view. Only normal ground
 * walking or sneaking is silenced; sprinting, landing, swimming, attacks, containers and block
 * interaction keep their vanilla sounds and vibrations.
 */
public final class StepSilenceRules {
    private StepSilenceRules() {
    }

    public static boolean shouldSilence(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living.isSprinting() || !living.onGround()) {
            return false;
        }
        WearerAbilities abilities = AbilityCache.get(living);
        if (abilities.stepSilence() == null) {
            return false;
        }
        long now = living.level().getGameTime();
        return abilities.hasStepSilence(now, EffectStateService.exposureUntil(living), living.isCrouching());
    }
}
