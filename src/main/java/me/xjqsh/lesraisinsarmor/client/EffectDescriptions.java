package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shared effect-to-text formatter used by static tooltips, JEI and EMI. It reads only synchronized
 * definitions and registries; it never takes a Player and never resolves the wearer's equipment.
 * Availability checks use the caller's captured registry access so optional content can be hidden
 * without touching world or player state later.
 */
public final class EffectDescriptions {
    private EffectDescriptions() {
    }

    public record Context(@Nullable RegistryAccess registries) {
        public static final Context EMPTY = new Context(null);

        public static Context of(@Nullable Level level) {
            return level == null ? EMPTY : new Context(level.registryAccess());
        }
    }

    public static List<Component> lines(List<EffectSpec> effects, Context context) {
        List<Component> lines = new ArrayList<>();
        appendTo(lines, effects, context);
        return List.copyOf(lines);
    }

    public static void appendTo(List<Component> lines, List<EffectSpec> effects, Context context) {
        if (effects == null) {
            return;
        }
        for (EffectSpec spec : effects) {
            EffectTypes.resolve(spec).result().ifPresent(effect -> {
                MutableComponent line = describe(effect, context);
                if (line != null) {
                    lines.add(line.withStyle(style(effect)));
                }
            });
        }
    }

    @Nullable
    public static MutableComponent describe(EffectSpec spec, Context context) {
        if (spec == null) {
            return null;
        }
        return EffectTypes.resolve(spec).result().map(effect -> describe(effect, context)).orElse(null);
    }

    @Nullable
    public static MutableComponent describe(ResolvedEffect effect, Context context) {
        if (effect instanceof ResolvedEffect.Attribute attribute) {
            Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.getHolder(attribute.attribute()).orElse(null);
            if (holder == null) {
                return null;
            }
            String amount = attribute.operation() == AttributeModifier.Operation.ADD_VALUE
                    ? format(attribute.amount())
                    : Math.round(attribute.amount() * 100.0D) + "%";
            return Component.translatable("tooltip.lrarmor.attribute", amount,
                    Component.translatable(holder.value().getDescriptionId()));
        }
        if (effect instanceof ResolvedEffect.DamageReduction reduction) {
            if (!filterAvailable(reduction.filter(), context)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_reduction",
                    filterName(reduction.filter()), Math.round(reduction.ratio() * 100.0F));
        }
        if (effect instanceof ResolvedEffect.DamageVulnerability vulnerability) {
            if (!filterAvailable(vulnerability.filter(), context)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_vulnerability",
                    filterName(vulnerability.filter()), Math.round(vulnerability.ratio() * 100.0F));
        }
        if (effect instanceof ResolvedEffect.DamageImmunity immunity) {
            if (!filterAvailable(immunity.filter(), context)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_immunity", filterName(immunity.filter()));
        }
        if (effect instanceof ResolvedEffect.EffectImmunity immunity) {
            MutableComponent names = effectNames(immunity.effects());
            return names == null ? null : Component.translatable("tooltip.lrarmor.effect_immunity", names);
        }
        if (effect instanceof ResolvedEffect.EffectDuration duration) {
            MutableComponent names = effectNames(duration.effects());
            if (names == null) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.effect_duration_targets",
                    Math.round(duration.multiplier() * 100.0D) + "%", names);
        }
        if (effect instanceof ResolvedEffect.Rescue rescue) {
            return Component.translatable("tooltip.lrarmor.rescue",
                    Math.round(rescue.threshold() * 100.0F), rescue.regenerationAmplifier() + 1,
                    rescue.regenerationDuration(), rescue.cooldownTicks());
        }
        if (effect instanceof ResolvedEffect.StepSilence silence) {
            return Component.translatable(silence.mode() == ResolvedEffect.StepSilence.Mode.SNEAK_ONLY
                    ? "tooltip.lrarmor.step_silence_sneak" : "tooltip.lrarmor.step_silence_walk");
        }
        if (effect instanceof ResolvedEffect.Visibility visibility) {
            if (visibility.stillTicks() <= 0) {
                return Component.translatable("tooltip.lrarmor.visibility",
                        format(visibility.multiplier()));
            }
            return Component.translatable("tooltip.lrarmor.visibility_still", format(visibility.multiplier()),
                    visibility.stillTicks(), format(visibility.stillMultiplier()));
        }
        if (effect instanceof ResolvedEffect.Exposure exposure) {
            return Component.translatable("tooltip.lrarmor.exposure", exposure.ticks(),
                    Component.translatable(exposure.onAttack() && exposure.onHurt()
                            ? "tooltip.lrarmor.exposure_both"
                            : exposure.onAttack() ? "tooltip.lrarmor.exposure_attack"
                            : "tooltip.lrarmor.exposure_hurt"));
        }
        if (effect instanceof ResolvedEffect.Scan scan) {
            return Component.translatable("tooltip.lrarmor.scan", format(scan.radius()),
                    scan.durationTicks(), scan.cooldownTicks(), scan.durabilityCost());
        }
        if (effect instanceof ResolvedEffect.Exhaustion exhaustion) {
            return Component.translatable("tooltip.lrarmor.exhaustion",
                    format(exhaustion.generalMultiplier()), format(exhaustion.sprintMultiplier()));
        }
        return null;
    }

    public static ChatFormatting style(ResolvedEffect effect) {
        return negative(effect) ? ChatFormatting.RED : ChatFormatting.BLUE;
    }

    public static boolean negative(ResolvedEffect effect) {
        return effect instanceof ResolvedEffect.DamageVulnerability
                || effect instanceof ResolvedEffect.Exposure
                || effect instanceof ResolvedEffect.Exhaustion exhaustion
                && (exhaustion.generalMultiplier() > 1.0D || exhaustion.sprintMultiplier() > 1.0D)
                || effect instanceof ResolvedEffect.Attribute attribute && attribute.amount() < 0.0D
                || effect instanceof ResolvedEffect.Visibility visibility && visibility.multiplier() > 1.0D;
    }

    public static boolean filterAvailable(@Nullable ResolvedEffect.DamageFilter filter, Context context) {
        if (filter == null || filter.type() == null && filter.tag() == null && filter.category() == null) {
            return true;
        }
        RegistryAccess registries = context.registries();
        if (registries == null) {
            return true;
        }
        if (filter.type() != null) {
            return registries.registry(Registries.DAMAGE_TYPE)
                    .map(registry -> registry.containsKey(filter.type()))
                    .orElse(false);
        }
        if (filter.tag() != null) {
            return tagHasEntries(registries, TagKey.create(Registries.DAMAGE_TYPE, filter.tag()));
        }
        return switch (filter.category()) {
            case BULLET -> tagHasEntries(registries, ModTags.BULLETS);
            default -> true;
        };
    }

    public static Component filterName(@Nullable ResolvedEffect.DamageFilter filter) {
        if (filter == null || filter.type() == null && filter.tag() == null && filter.category() == null) {
            return Component.translatable("tooltip.lrarmor.filter.all");
        }
        if (filter.type() != null) {
            return Component.literal(filter.type().toString());
        }
        if (filter.tag() != null) {
            return Component.literal("#" + filter.tag());
        }
        return Component.translatable("tooltip.lrarmor.filter." + filter.category().name().toLowerCase(Locale.ROOT));
    }

    public static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-9D) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static boolean tagHasEntries(RegistryAccess registries, TagKey<net.minecraft.world.damagesource.DamageType> tag) {
        return registries.registry(Registries.DAMAGE_TYPE)
                .flatMap(registry -> registry.getTag(tag))
                .map(HolderSet.Named::size)
                .orElse(0) > 0;
    }

    @Nullable
    private static MutableComponent effectNames(Iterable<ResourceLocation> ids) {
        MutableComponent names = Component.empty();
        boolean first = true;
        for (ResourceLocation id : ids) {
            Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.getHolder(id).orElse(null);
            if (holder == null) {
                continue;
            }
            if (!first) {
                names.append(", ");
            }
            names.append(Component.translatable(holder.value().getDescriptionId()));
            first = false;
        }
        return first ? null : names;
    }
}
