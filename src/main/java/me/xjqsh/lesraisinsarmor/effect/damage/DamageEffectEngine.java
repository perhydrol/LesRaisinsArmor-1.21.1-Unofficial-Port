package me.xjqsh.lesraisinsarmor.effect.damage;

import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure damage calculations. No event, DamageContainer or entity is passed in; the adapter supplies
 * the numbers captured at the start of this mod's listener and commits a single result.
 *
 * <p>All matching specializations are multiplied as remaining factors. A damage type in the bullet
 * tag is never evaluated by the non-bullet projectile category. For armor-bypassing bullets the
 * combined bullet reduction rate is halved, not applied as a separate additive step.</p>
 */
public final class DamageEffectEngine {
    private static final float MAX_RESULT = 1_000_000.0F;

    private DamageEffectEngine() {
    }

    public record PreContext(float damage, float absorption, DamageProfile profile) {
        public PreContext {
            if (!Float.isFinite(damage) || !Float.isFinite(absorption)) {
                throw new IllegalArgumentException("Damage values must be finite");
            }
        }
    }

    public record PreResult(float newDamage, boolean changed) {
    }

    public record RescueTrigger(EffectContribution contribution, ResolvedEffect.Rescue effect) {
    }

    public record RescueRegeneration(int duration, int amplifier) {
        public RescueRegeneration {
            if (duration < 1 || amplifier < 0 || amplifier > 255) {
                throw new IllegalArgumentException("Invalid combined regeneration");
            }
        }
    }

    /**
     * Combines all rescue effects that passed eligibility and cooldown checks into one deliberate
     * regeneration application. This does not rely on vanilla same-effect merging and preserves
     * one independent cooldown per source. Each extra source raises the amplifier by one.
     */
    @Nullable
    public static RescueRegeneration combineRescue(List<RescueTrigger> triggers) {
        if (triggers == null || triggers.isEmpty()) {
            return null;
        }
        int duration = 0;
        int amplifier = 0;
        for (RescueTrigger trigger : triggers) {
            duration = Math.max(duration, trigger.effect().regenerationDuration());
            amplifier = Math.max(amplifier, trigger.effect().regenerationAmplifier());
        }
        amplifier = Math.min(255, amplifier + triggers.size() - 1);
        return new RescueRegeneration(duration, amplifier);
    }

    public static PreResult reduce(PreContext context, List<EffectContribution> contributions) {
        if (context.damage() <= 0.0F) {
            return new PreResult(context.damage(), false);
        }
        float absorbed = Math.min(Math.max(context.absorption(), 0.0F), context.damage());
        float exposed = context.damage() - absorbed;

        boolean immune = false;
        double generalFactor = 1.0D;
        double bulletFactor = 1.0D;
        double vulnerabilityFactor = 1.0D;
        boolean changed = false;

        for (EffectContribution contribution : contributions) {
            ResolvedEffect effect = contribution.effect();
            if (effect instanceof ResolvedEffect.DamageImmunity immunity) {
                if (immunity.matches(context.profile())) {
                    immune = true;
                    changed = true;
                }
            } else if (effect instanceof ResolvedEffect.DamageReduction reduction) {
                if (!reduction.matches(context.profile())) {
                    continue;
                }
                if (isBulletSpecific(reduction.filter())) {
                    bulletFactor *= 1.0D - reduction.ratio();
                } else {
                    generalFactor *= 1.0D - reduction.ratio();
                }
                changed = true;
            } else if (effect instanceof ResolvedEffect.DamageVulnerability vulnerability) {
                if (vulnerability.matches(context.profile())) {
                    vulnerabilityFactor *= 1.0D + vulnerability.ratio();
                    changed = true;
                }
            }
        }

        if (!changed) {
            return new PreResult(context.damage(), false);
        }
        if (immune) {
            return new PreResult(clamp(absorbed), Float.compare(absorbed, context.damage()) != 0);
        }

        double remaining = exposed * generalFactor;
        if (context.profile().isBullet() && bulletFactor < 1.0D) {
            // Halve the already-combined bullet reduction rate when the hit bypasses armor.
            double applied = context.profile().isArmorBypassing()
                    ? (1.0D + bulletFactor) * 0.5D
                    : bulletFactor;
            remaining *= applied;
        }
        remaining *= vulnerabilityFactor;
        float result = clamp((float) (absorbed + remaining));
        return new PreResult(result, Float.compare(result, context.damage()) != 0);
    }

    /**
     * Post-damage rescue eligibility. Only a real, non-lethal health loss strictly below the
     * threshold qualifies. This avoids predicting damage before armor, absorption and shields.
     */
    public static List<RescueTrigger> rescueCandidatesAfterDamage(float health, float maxHealth,
            float actualDamage, List<EffectContribution> contributions) {
        if (actualDamage <= 0.0F || health <= 0.0F || maxHealth <= 0.0F) {
            return List.of();
        }
        List<RescueTrigger> result = new ArrayList<>();
        double threshold = maxHealth * 0.3D;
        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.Rescue rescue)) {
                continue;
            }
            threshold = maxHealth * (double) rescue.threshold();
            if (health < threshold - 1.0E-4D) {
                result.add(new RescueTrigger(contribution, rescue));
            }
        }
        return result;
    }

    private static boolean isBulletSpecific(@Nullable ResolvedEffect.DamageFilter filter) {
        return filter != null && (filter.category() == ResolvedEffect.DamageFilter.Category.BULLET
                || ModTags.BULLETS.location().equals(filter.tag()));
    }

    private static float clamp(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(MAX_RESULT, value));
    }
}
