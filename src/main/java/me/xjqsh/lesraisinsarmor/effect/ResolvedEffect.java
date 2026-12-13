package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

/**
 * A validated, typed effect. Data packs provide strings; this value is what the runtime consumes.
 * Each implementation owns its aggregation semantics.
 */
public sealed interface ResolvedEffect {
    Kind kind();

    enum Kind {
        ATTRIBUTE,
        DAMAGE_REDUCTION,
        RESCUE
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
     * Optional damage-source filter. At most one of the exact type and tag may be set.
     */
    record DamageFilter(@Nullable ResourceLocation type, @Nullable ResourceLocation tag) {
        public DamageFilter {
            if (type != null && tag != null) {
                throw new IllegalArgumentException("A damage filter cannot use both type and tag");
            }
        }

        public boolean matches(DamageProfile profile) {
            if (type != null) {
                return type.equals(profile.type());
            }
            if (tag != null) {
                return profile.tags().contains(TagKey.create(Registries.DAMAGE_TYPE, tag));
            }
            return true;
        }

        public static DamageFilter ofType(ResourceLocation type) {
            return new DamageFilter(type, null);
        }

        public static DamageFilter ofTag(ResourceLocation tag) {
            return new DamageFilter(null, tag);
        }
    }
}
