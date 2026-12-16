package me.xjqsh.lesraisinsarmor.runtime;

import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import net.minecraft.world.entity.LivingEntity;

/**
 * Only movement-caused exhaustion is scaled. Food consumption, natural regeneration and other
 * mods' exhaustion calls are outside this hook. Sprinting uses the sprint multiplier on top of the
 * general multiplier; walking, swimming and other movement use the general multiplier alone.
 */
public final class ExhaustionRules {
    private ExhaustionRules() {
    }

    public static float scale(LivingEntity entity, float amount) {
        if (amount <= 0.0F) {
            return amount;
        }
        WearerAbilities abilities = AbilityCache.get(entity);
        double multiplier = abilities.exhaustionGeneral()
                * (entity.isSprinting() ? abilities.exhaustionSprint() : 1.0D);
        if (multiplier == 1.0D) {
            return amount;
        }
        return (float) Math.max(0.0D, amount * multiplier);
    }
}
