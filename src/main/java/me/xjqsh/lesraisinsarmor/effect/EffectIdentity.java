package me.xjqsh.lesraisinsarmor.effect;

import com.mojang.serialization.DataResult;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Semantic identity of an effect, shared by viewer grouping. Balance values stay out of the
 * identity; targets and behaviour switches stay in. For valid definitions the identity is built
 * from the decoder's typed result so defaults and normalization come from one place. The typed
 * encoding is adopted only when it matches the historical raw-parameter encoding; any drift keeps
 * the historical encoding so existing viewer page IDs stay stable, and the conflict is pinned by
 * tests. Invalid definitions keep the historical encoding so their error reporting and grouping
 * paths do not change.
 */
public final class EffectIdentity {
    private EffectIdentity() {
    }

    public static String of(EffectSpec spec) {
        String legacy = legacy(spec);
        DataResult<ResolvedEffect> resolved = EffectTypes.resolve(spec);
        if (resolved.error().isPresent()) {
            return legacy;
        }
        String typed = typed(spec, resolved.result().orElseThrow());
        return legacy.equals(typed) ? typed : legacy;
    }

    static String legacy(EffectSpec spec) {
        Map<String, String> params = spec.params();
        StringBuilder result = base(spec);
        append(result, "attribute", params.get("attribute"));
        if (params.containsKey("attribute")) {
            append(result, "operation",
                    params.getOrDefault("operation", "add_value").toLowerCase(Locale.ROOT));
        }
        append(result, "damage_type", params.get("damage_type"));
        String tag = params.get("damage_type_tag");
        append(result, "damage_type_tag",
                tag == null ? null : tag.startsWith("#") ? tag.substring(1) : tag);
        String category = params.get("category");
        append(result, "category", category == null ? null : category.toUpperCase(Locale.ROOT));
        String effects = params.get("effects");
        append(result, "effects", effects == null || effects.isBlank() ? null : canonicalList(effects));
        if (EffectTypes.STEP_SILENCE.equals(spec.type())) {
            append(result, "sneak_only",
                    params.getOrDefault("sneak_only", "false").toLowerCase(Locale.ROOT));
        }
        if (EffectTypes.EXPOSURE.equals(spec.type())) {
            append(result, "on_attack",
                    params.getOrDefault("on_attack", "false").toLowerCase(Locale.ROOT));
            append(result, "on_hurt",
                    params.getOrDefault("on_hurt", "true").toLowerCase(Locale.ROOT));
        }
        return result.toString();
    }

    static String typed(EffectSpec spec, ResolvedEffect effect) {
        StringBuilder result = base(spec);
        if (effect instanceof ResolvedEffect.Attribute attribute) {
            append(result, "attribute", attribute.attribute().toString());
            append(result, "operation", attribute.operation().getSerializedName());
        } else if (effect instanceof ResolvedEffect.DamageReduction reduction) {
            appendFilter(result, reduction.filter());
        } else if (effect instanceof ResolvedEffect.DamageVulnerability vulnerability) {
            appendFilter(result, vulnerability.filter());
        } else if (effect instanceof ResolvedEffect.DamageImmunity immunity) {
            appendFilter(result, immunity.filter());
        } else if (effect instanceof ResolvedEffect.EffectImmunity immunity) {
            append(result, "effects", canonicalResources(immunity.effects()));
        } else if (effect instanceof ResolvedEffect.EffectDuration duration) {
            append(result, "effects", canonicalResources(duration.effects()));
        } else if (effect instanceof ResolvedEffect.StepSilence silence) {
            append(result, "sneak_only",
                    silence.mode() == ResolvedEffect.StepSilence.Mode.SNEAK_ONLY ? "true" : "false");
        } else if (effect instanceof ResolvedEffect.Exposure exposure) {
            append(result, "on_attack", Boolean.toString(exposure.onAttack()));
            append(result, "on_hurt", Boolean.toString(exposure.onHurt()));
        }
        return result.toString();
    }

    private static StringBuilder base(EffectSpec spec) {
        return new StringBuilder(spec.type().toString())
                .append('\u0000').append(spec.key());
    }

    private static void appendFilter(StringBuilder result, @Nullable ResolvedEffect.DamageFilter filter) {
        if (filter == null) {
            return;
        }
        if (filter.type() != null) {
            append(result, "damage_type", filter.type().toString());
        }
        if (filter.tag() != null) {
            append(result, "damage_type_tag", filter.tag().toString());
        }
        if (filter.category() != null) {
            append(result, "category", filter.category().name());
        }
    }

    private static void append(StringBuilder result, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            result.append('\u0000').append(key).append('=').append(value);
        }
    }

    private static String canonicalList(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    private static String canonicalResources(Iterable<ResourceLocation> resources) {
        StringBuilder result = new StringBuilder();
        List<String> names = new ArrayList<>();
        for (ResourceLocation resource : resources) {
            names.add(resource.toString());
        }
        names.stream().distinct().sorted().forEach(name -> {
            if (result.length() > 0) {
                result.append(',');
            }
            result.append(name);
        });
        return result.toString();
    }
}
