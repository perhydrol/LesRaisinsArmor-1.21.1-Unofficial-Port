package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A validated, typed effect. Data packs provide strings; this value is what the runtime consumes.
 * Each implementation owns its aggregation semantics.
 */
public sealed interface ResolvedEffect {
    Kind kind();

    enum Kind {
        ATTRIBUTE,
        DAMAGE_REDUCTION,
        DAMAGE_VULNERABILITY,
        DAMAGE_IMMUNITY,
        RESCUE,
        EFFECT_IMMUNITY,
        EFFECT_DURATION,
        STEP_SILENCE,
        VISIBILITY,
        EXPOSURE,
        SCAN,
        EXHAUSTION
    }

    record Attribute(ResourceLocation attribute, double amount, AttributeModifier.Operation operation)
            implements ResolvedEffect {
        @Override
        public Kind kind() {
            return Kind.ATTRIBUTE;
        }
    }

    record DamageReduction(float ratio, @Nullable DamageFilter filter) implements ResolvedEffect {
        @Override
        public Kind kind() {
            return Kind.DAMAGE_REDUCTION;
        }

        public boolean matches(DamageProfile profile) {
            return filter == null || filter.matches(profile);
        }
    }

    record DamageVulnerability(float ratio, @Nullable DamageFilter filter) implements ResolvedEffect {
        public DamageVulnerability {
            if (!Float.isFinite(ratio) || ratio < 0.0F || ratio > 10.0F) {
                throw new IllegalArgumentException("damage_vulnerability ratio must be in [0, 10]");
            }
        }

        @Override
        public Kind kind() {
            return Kind.DAMAGE_VULNERABILITY;
        }

        public boolean matches(DamageProfile profile) {
            return filter == null || filter.matches(profile);
        }
    }

    record DamageImmunity(DamageFilter filter) implements ResolvedEffect {
        public DamageImmunity {
            if (filter == null) {
                throw new IllegalArgumentException("damage_immunity requires a damage filter");
            }
        }

        @Override
        public Kind kind() {
            return Kind.DAMAGE_IMMUNITY;
        }

        public boolean matches(DamageProfile profile) {
            return filter.matches(profile);
        }
    }

    record EffectImmunity(Set<ResourceLocation> effects) implements ResolvedEffect {
        public EffectImmunity {
            if (effects == null || effects.isEmpty()) {
                throw new IllegalArgumentException("effect_immunity requires at least one effect");
            }
            effects = Set.copyOf(new LinkedHashSet<>(effects));
        }

        @Override
        public Kind kind() {
            return Kind.EFFECT_IMMUNITY;
        }
    }

    record EffectDuration(List<ResourceLocation> effects, double multiplier) implements ResolvedEffect {
        public EffectDuration {
            if (effects == null || effects.isEmpty()) {
                throw new IllegalArgumentException("effect_duration requires at least one effect");
            }
            if (!Double.isFinite(multiplier) || multiplier <= 0.0D || multiplier > 10.0D) {
                throw new IllegalArgumentException("effect_duration multiplier must be in (0, 10]");
            }
            effects = List.copyOf(effects);
        }

        @Override
        public Kind kind() {
            return Kind.EFFECT_DURATION;
        }
    }

    record StepSilence(Mode mode) implements ResolvedEffect {
        public enum Mode {
            WALK_AND_SNEAK,
            SNEAK_ONLY
        }

        public StepSilence {
            if (mode == null) {
                throw new IllegalArgumentException("step_silence mode must not be null");
            }
        }

        @Override
        public Kind kind() {
            return Kind.STEP_SILENCE;
        }
    }

    record Visibility(double multiplier, int stillTicks, double stillMultiplier) implements ResolvedEffect {
        public Visibility {
            if (!Double.isFinite(multiplier) || multiplier < 0.0D || multiplier > 10.0D) {
                throw new IllegalArgumentException("visibility multiplier must be in [0, 10]");
            }
            if (stillTicks < 0 || stillTicks > 2400) {
                throw new IllegalArgumentException("visibility still_ticks is outside the supported range");
            }
            if (!Double.isFinite(stillMultiplier) || stillMultiplier < 0.0D || stillMultiplier > 10.0D) {
                throw new IllegalArgumentException("visibility still_multiplier must be in [0, 10]");
            }
        }

        @Override
        public Kind kind() {
            return Kind.VISIBILITY;
        }
    }

    record Exposure(int ticks, boolean onAttack, boolean onHurt) implements ResolvedEffect {
        public Exposure {
            if (ticks < 1 || ticks > 100_000) {
                throw new IllegalArgumentException("exposure ticks is outside the supported range");
            }
            if (!onAttack && !onHurt) {
                throw new IllegalArgumentException("exposure requires on_attack or on_hurt");
            }
        }

        @Override
        public Kind kind() {
            return Kind.EXPOSURE;
        }
    }

    record Scan(float radius, int durationTicks, int cooldownTicks, int durabilityCost) implements ResolvedEffect {
        public static final float DEFAULT_RADIUS = 12.0F;
        public static final int DEFAULT_DURATION = 100;
        public static final int DEFAULT_COOLDOWN = 600;
        public static final int DEFAULT_COST = 2;

        public Scan {
            if (!Float.isFinite(radius) || radius < 1.0F || radius > 16.0F) {
                throw new IllegalArgumentException("scan radius must be in [1, 16]");
            }
            if (durationTicks < 1 || durationTicks > 200) {
                throw new IllegalArgumentException("scan duration is outside the supported range");
            }
            if (cooldownTicks < 0 || cooldownTicks > 1_000_000) {
                throw new IllegalArgumentException("scan cooldown is outside the supported range");
            }
            if (durabilityCost < 0 || durabilityCost > 100) {
                throw new IllegalArgumentException("scan durability cost is outside the supported range");
            }
        }

        @Override
        public Kind kind() {
            return Kind.SCAN;
        }
    }

    record Exhaustion(double generalMultiplier, double sprintMultiplier) implements ResolvedEffect {
        public Exhaustion {
            if (!Double.isFinite(generalMultiplier) || generalMultiplier < 0.0D || generalMultiplier > 10.0D
                    || !Double.isFinite(sprintMultiplier) || sprintMultiplier < 0.0D
                    || sprintMultiplier > 10.0D) {
                throw new IllegalArgumentException("exhaustion multipliers must be finite and in [0, 10]");
            }
        }

        @Override
        public Kind kind() {
            return Kind.EXHAUSTION;
        }
    }

    record Rescue(float threshold, int cooldownTicks, int regenerationDuration, int regenerationAmplifier)
            implements ResolvedEffect {
        public static final float DEFAULT_THRESHOLD = 0.3F;
        public static final int DEFAULT_COOLDOWN_TICKS = 600;
        public static final int DEFAULT_REGENERATION_DURATION = 100;
        public static final int DEFAULT_REGENERATION_AMPLIFIER = 3;

        public Rescue {
            if (!Float.isFinite(threshold) || threshold <= 0.0F || threshold > 1.0F) {
                throw new IllegalArgumentException("Rescue threshold must be in (0, 1]");
            }
            if (cooldownTicks < 0 || cooldownTicks > 1_000_000) {
                throw new IllegalArgumentException("Rescue cooldown is outside the supported range");
            }
            if (regenerationDuration < 1 || regenerationDuration > 100_000) {
                throw new IllegalArgumentException("Rescue regeneration duration is outside the supported range");
            }
            if (regenerationAmplifier < 0 || regenerationAmplifier > 255) {
                throw new IllegalArgumentException("Rescue regeneration amplifier is outside the supported range");
            }
        }

        @Override
        public Kind kind() {
            return Kind.RESCUE;
        }
    }

    /**
     * Optional damage-source filter. At most one of exact type, tag and category may be set.
     */
    record DamageFilter(@Nullable ResourceLocation type, @Nullable ResourceLocation tag,
            @Nullable Category category) {
        public enum Category {
            BULLET,
            PROJECTILE,
            EXPLOSION,
            FIRE,
            MAGIC,
            FALL,
            CONTACT
        }

        public DamageFilter {
            int selectors = (type != null ? 1 : 0) + (tag != null ? 1 : 0) + (category != null ? 1 : 0);
            if (selectors > 1) {
                throw new IllegalArgumentException("A damage filter can only use one selector");
            }
        }

        public DamageFilter(@Nullable ResourceLocation type, @Nullable ResourceLocation tag) {
            this(type, tag, null);
        }

        public boolean matches(DamageProfile profile) {
            if (type != null) {
                return type.equals(profile.type());
            }
            if (tag != null) {
                return profile.tags().contains(TagKey.create(Registries.DAMAGE_TYPE, tag));
            }
            if (category == null) {
                return true;
            }
            return switch (category) {
                case BULLET -> profile.isBullet();
                case PROJECTILE -> profile.isProjectile() && !profile.isBullet();
                case EXPLOSION -> profile.isExplosion();
                case FIRE -> profile.isFire();
                case MAGIC -> profile.isMagic();
                case FALL -> profile.isFall();
                case CONTACT -> profile.isContact();
            };
        }

        public static DamageFilter ofType(ResourceLocation type) {
            return new DamageFilter(type, null, null);
        }

        public static DamageFilter ofTag(ResourceLocation tag) {
            return new DamageFilter(null, tag, null);
        }

        public static DamageFilter ofCategory(Category category) {
            return new DamageFilter(null, null, category);
        }
    }
}
