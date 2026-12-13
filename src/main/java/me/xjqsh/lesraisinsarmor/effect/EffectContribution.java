package me.xjqsh.lesraisinsarmor.effect;

/**
 * One resolved contribution. Equality includes the source, the raw definition and the typed effect;
 * two identical plugin items in different slots therefore produce two distinct contributions.
 */
public record EffectContribution(EffectSource source, EffectSpec spec, ResolvedEffect effect) {
    public EffectContribution {
        if (source == null || spec == null || effect == null) {
            throw new IllegalArgumentException("Effect contribution parts must not be null");
        }
    }

    public String key() {
        return source.stableKey();
    }
}
