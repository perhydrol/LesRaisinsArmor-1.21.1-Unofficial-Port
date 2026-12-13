package me.xjqsh.lesraisinsarmor.effect.damage;

import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure damage calculations. No event, DamageContainer or entity is passed in; the adapter supplies
 * the numbers captured at the start of this mod's listener and commits a single result.
 */
public final class DamageEffectEngine {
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

    public record IncomingContext(float damage, float health, float maxHealth, DamageProfile profile) {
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
        boolean changed = false;

        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.DamageReduction reduction)) {
                continue;
            }
            if (!reduction.matches(context.profile())) {
                continue;
            }
            exposed *= 1.0F - reduction.ratio();
            changed = true;
        }

        if (!changed) {
            return new PreResult(context.damage(), false);
        }
        float result = Math.max(0.0F, absorbed + exposed);
        return new PreResult(result, Float.compare(result, context.damage()) != 0);
    }

    public static List<RescueTrigger> rescueCandidates(IncomingContext context,
            List<EffectContribution> contributions) {
        if (context.damage() <= 0.0F || context.health() <= 0.0F) {
            return List.of();
        }
        List<RescueTrigger> result = new ArrayList<>();
        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.Rescue rescue)) {
                continue;
            }
            double projectedHealth = context.health() - context.damage();
            double threshold = context.maxHealth() * (double) rescue.threshold();
            // A hit that lands exactly on the threshold does not trigger. The epsilon avoids
            // float representation turning an exact boundary into a "slightly below" value.
            if (projectedHealth < threshold - 1.0E-4D) {
                result.add(new RescueTrigger(contribution, rescue));
            }
        }
        return result;
    }
}
