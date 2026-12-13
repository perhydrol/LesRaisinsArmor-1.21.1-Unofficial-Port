package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.jetbrains.annotations.Nullable;

/**
 * Derived, side-effect-free ability flags for one wearer. The cache stores only numbers and enums;
 * it never stores ItemStacks, levels or entities. Single-piece visibility is pre-multiplied into
 * both the crouching and non-crouching values, while suit stealth only applies while crouching and
 * is removed from the without-suit value used when exposed.
 */
public record WearerAbilities(
        ResolvedEffect.StepSilence.Mode stepSilence,
        boolean stepSilenceFromSuit,
        double visibilityNormal,
        double visibilityWithoutSuit,
        int visibilityStillTicks,
        double visibilityStillNormal,
        double visibilityStillWithoutSuit,
        int exposureTicks,
        boolean exposeOnAttack,
        boolean exposeOnHurt,
        @Nullable ResolvedEffect.Scan scan,
        double exhaustionGeneral,
        double exhaustionSprint) {

    public static final WearerAbilities NONE = new WearerAbilities(
            null, false, 1.0D, 1.0D, 0, 1.0D, 1.0D, 0, false, false, null, 1.0D, 1.0D);

    public boolean hasStepSilence(long gameTime, long exposedUntil, boolean crouching) {
        if (stepSilence == null) {
            return false;
        }
        if (stepSilenceFromSuit && exposedUntil > gameTime) {
            return false;
        }
        return stepSilence == ResolvedEffect.StepSilence.Mode.WALK_AND_SNEAK || crouching;
    }

    public double visibility(long gameTime, long exposedUntil, boolean still, boolean crouching) {
        boolean suitStealth = crouching && exposedUntil <= gameTime;
        if (still && visibilityStillTicks > 0) {
            return suitStealth ? visibilityStillNormal : visibilityStillWithoutSuit;
        }
        return suitStealth ? visibilityNormal : visibilityWithoutSuit;
    }

    public boolean hasConditionalVisibility() {
        return visibilityNormal != 1.0D || visibilityWithoutSuit != 1.0D
                || visibilityStillNormal != 1.0D || visibilityStillWithoutSuit != 1.0D;
    }
}
