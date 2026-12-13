package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.jetbrains.annotations.Nullable;

/**
 * Derived, side-effect-free ability flags for one wearer. The cache stores only numbers and enums;
 * it never stores ItemStacks, levels or entities. Visibility products are pre-divided for the
 * exposed case so a perception event performs no equipment resolution.
 */
public record WearerAbilities(
        ResolvedEffect.StepSilence.Mode stepSilence,
        boolean stepSilenceFromSuit,
        double visibilityNormal,
        double visibilityExposed,
        int visibilityStillTicks,
        double visibilityStillNormal,
        double visibilityStillExposed,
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
        boolean exposed = exposedUntil > gameTime;
        if (still && visibilityStillTicks > 0) {
            return exposed ? visibilityStillExposed : visibilityStillNormal;
        }
        return exposed ? visibilityExposed : visibilityNormal;
    }

    public boolean hasConditionalVisibility() {
        return visibilityNormal != 1.0D || visibilityExposed != 1.0D
                || visibilityStillNormal != 1.0D || visibilityStillExposed != 1.0D;
    }
}
