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
 * identity; targets and behaviour switches stay in. Normal valid definitions use the decoder's
 * typed result so defaults and normalization have one source. Invalid definitions keep the
 * historical encoding for their existing error paths. Historical ID conflicts (unqualified
 * resource IDs and unrelated parameters the old encoding still included) use an explicit
 * compatibility branch so existing viewer page IDs stay stable; tests pin both paths.
 */
public final class EffectIdentity {
    private EffectIdentity() {
    }

    public static String of(EffectSpec spec) {
        DataResult<ResolvedEffect> resolved = EffectTypes.resolve(spec);
        if (resolved.error().isPresent()) {
            return legacy(spec);
        }
        if (needsLegacyCompatibility(spec)) {
            return legacy(spec);
        }
        return typed(spec, resolved.result().orElseThrow());
    }

    /**
     * Explicit compatibility list for historical encodings that the typed form would change:
     * unqualified resource IDs (default namespace) and legacy generic keys that the effect type
     * does not semantically use. Normal qualified definitions never take this branch.
     */
    static boolean needsLegacyCompatibility(EffectSpec spec) {
        Map<String, String> params = spec.params();
        ResourceLocation type = spec.type();
        boolean attribute = EffectTypes.ATTRIBUTE.equals(type);
        if (!attribute && (params.containsKey("attribute") || params.containsKey("operation"))) {
            return true;
        }
        boolean filter = EffectTypes.DAMAGE_REDUCTION.equals(type)
                || EffectTypes.DAMAGE_VULNERABILITY.equals(type)
                || EffectTypes.DAMAGE_IMMUNITY.equals(type);
        if (!filter && (params.containsKey("damage_type")
                || params.containsKey("damage_type_tag") || params.containsKey("category"))) {
            return true;
        }
        boolean effectList = EffectTypes.EFFECT_IMMUNITY.equals(type)
                || EffectTypes.EFFECT_DURATION.equals(type);
        if (!effectList && params.containsKey("effects")) {
            return true;
        }
        if (unqualified(params.get("attribute")) || unqualified(params.get("damage_type"))) {
            return true;
        }
        String tag = params.get("damage_type_tag");
        if (tag != null) {
            String normalized = tag.startsWith("#") ? tag.substring(1) : tag;
            if (unqualified(normalized)) {
                return true;
            }
        }
        String effects = params.get("effects");
        if (effects != null) {
            for (String part : effects.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && unqualified(trimmed)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean unqualified(@Nullable String value) {
        return value != null && !value.isBlank() && !value.contains(":");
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
