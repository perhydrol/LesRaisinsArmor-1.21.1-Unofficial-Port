package me.xjqsh.lesraisinsarmor.effect;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Code-side effect type registry. Data packs can only reference these IDs; they cannot supply a
 * Java class name. Parameter decoding is centralized here so armor, suit and plugin definitions
 * share the same validation and error messages. Decoded specs are cached because the same static
 * definitions are resolved on every 10-tick refresh and every damage event.
 *
 * <p>Optional effect IDs are accepted at decode time. They are matched by registry identity at the
 * event, so a missing Spore/TaCZ mod or a datapack reload never produces a hard load failure.</p>
 */
public final class EffectTypes {
    public static final ResourceLocation ATTRIBUTE = id("attribute");
    public static final ResourceLocation DAMAGE_REDUCTION = id("damage_reduction");
    public static final ResourceLocation DAMAGE_VULNERABILITY = id("damage_vulnerability");
    public static final ResourceLocation DAMAGE_IMMUNITY = id("damage_immunity");
    public static final ResourceLocation RESCUE = id("rescue");
    public static final ResourceLocation EFFECT_IMMUNITY = id("effect_immunity");
    public static final ResourceLocation EFFECT_DURATION = id("effect_duration");
    public static final ResourceLocation STEP_SILENCE = id("step_silence");
    public static final ResourceLocation VISIBILITY = id("visibility");
    public static final ResourceLocation EXPOSURE = id("exposure");
    public static final ResourceLocation SCAN = id("scan");
    public static final ResourceLocation EXHAUSTION = id("exhaustion");

    private static final double MAX_ATTRIBUTE_AMOUNT = 10_000.0D;
    private static final int MAX_CACHED_SPECS = 1024;
    private static final Map<ResourceLocation, EffectType> TYPES = new LinkedHashMap<>();
    private static final Map<EffectSpec, DataResult<ResolvedEffect>> CACHE = new ConcurrentHashMap<>();

    static {
        register(ATTRIBUTE, EffectTypes::decodeAttribute);
        register(DAMAGE_REDUCTION, EffectTypes::decodeDamageReduction);
        register(DAMAGE_VULNERABILITY, EffectTypes::decodeDamageVulnerability);
        register(DAMAGE_IMMUNITY, EffectTypes::decodeDamageImmunity);
        register(RESCUE, EffectTypes::decodeRescue);
        register(EFFECT_IMMUNITY, EffectTypes::decodeEffectImmunity);
        register(EFFECT_DURATION, EffectTypes::decodeEffectDuration);
        register(STEP_SILENCE, params -> new ResolvedEffect.StepSilence(
                boolParam(params, "sneak_only", false)
                        ? ResolvedEffect.StepSilence.Mode.SNEAK_ONLY
                        : ResolvedEffect.StepSilence.Mode.WALK_AND_SNEAK));
        register(VISIBILITY, EffectTypes::decodeVisibility);
        register(EXPOSURE, params -> new ResolvedEffect.Exposure(
                intParam(params, "ticks", 100),
                boolParam(params, "on_attack", false),
                boolParam(params, "on_hurt", true)));
        register(SCAN, params -> new ResolvedEffect.Scan(
                floatParam(params, "radius", ResolvedEffect.Scan.DEFAULT_RADIUS),
                intParam(params, "duration_ticks", ResolvedEffect.Scan.DEFAULT_DURATION),
                intParam(params, "cooldown_ticks", ResolvedEffect.Scan.DEFAULT_COOLDOWN),
                intParam(params, "durability_cost", ResolvedEffect.Scan.DEFAULT_COST)));
        register(EXHAUSTION, params -> new ResolvedEffect.Exhaustion(
                doubleParam(params, "general", 1.0D),
                doubleParam(params, "sprint", 1.0D)));
    }

    private EffectTypes() {
    }

    public static boolean supports(@Nullable ResourceLocation type) {
        return type != null && TYPES.containsKey(type);
    }

    public static DataResult<ResolvedEffect> resolve(EffectSpec spec) {
        DataResult<ResolvedEffect> cached = CACHE.get(spec);
        if (cached != null) {
            return cached;
        }
        DataResult<ResolvedEffect> result = decode(spec);
        if (CACHE.size() >= MAX_CACHED_SPECS) {
            CACHE.clear();
        }
        CACHE.put(spec, result);
        return result;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private static DataResult<ResolvedEffect> decode(EffectSpec spec) {
        EffectType type = TYPES.get(spec.type());
        if (type == null) {
            return DataResult.error(() -> "Unknown effect type " + spec.type());
        }
        try {
            return DataResult.success(type.decode(spec.params()));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }

    private static void register(ResourceLocation id, EffectType type) {
        TYPES.put(id, type);
    }

    private static ResolvedEffect decodeAttribute(Map<String, String> params) {
        ResourceLocation attributeId = requiredResource(params, "attribute");
        if (!BuiltInRegistries.ATTRIBUTE.containsKey(attributeId)) {
            throw new IllegalArgumentException("Unknown attribute " + attributeId);
        }
        double amount = doubleParam(params, "amount", null);
        if (Math.abs(amount) > MAX_ATTRIBUTE_AMOUNT) {
            throw new IllegalArgumentException("attribute amount exceeds " + MAX_ATTRIBUTE_AMOUNT);
        }
        AttributeModifier.Operation operation = operationParam(params, "operation", AttributeModifier.Operation.ADD_VALUE);
        return new ResolvedEffect.Attribute(attributeId, amount, operation);
    }

    private static ResolvedEffect decodeDamageReduction(Map<String, String> params) {
        float ratio = floatParam(params, "ratio", null);
        if (ratio < 0.0F || ratio > 1.0F) {
            throw new IllegalArgumentException("damage_reduction ratio must be in [0, 1]");
        }
        return new ResolvedEffect.DamageReduction(ratio, optionalFilter(params));
    }

    private static ResolvedEffect decodeDamageVulnerability(Map<String, String> params) {
        float ratio = floatParam(params, "ratio", null);
        if (ratio < 0.0F || ratio > 10.0F) {
            throw new IllegalArgumentException("damage_vulnerability ratio must be in [0, 10]");
        }
        return new ResolvedEffect.DamageVulnerability(ratio, optionalFilter(params));
    }

    private static ResolvedEffect decodeDamageImmunity(Map<String, String> params) {
        ResolvedEffect.DamageFilter filter = optionalFilter(params);
        if (filter == null) {
            throw new IllegalArgumentException("damage_immunity requires a damage filter");
        }
        return new ResolvedEffect.DamageImmunity(filter);
    }

    private static ResolvedEffect decodeRescue(Map<String, String> params) {
        float threshold = floatParam(params, "threshold", ResolvedEffect.Rescue.DEFAULT_THRESHOLD);
        int cooldown = intParam(params, "cooldown_ticks", ResolvedEffect.Rescue.DEFAULT_COOLDOWN_TICKS);
        int duration = intParam(params, "regeneration_duration",
                ResolvedEffect.Rescue.DEFAULT_REGENERATION_DURATION);
        int amplifier = intParam(params, "regeneration_amplifier",
                ResolvedEffect.Rescue.DEFAULT_REGENERATION_AMPLIFIER);
        return new ResolvedEffect.Rescue(threshold, cooldown, duration, amplifier);
    }

    private static ResolvedEffect decodeEffectImmunity(Map<String, String> params) {
        return new ResolvedEffect.EffectImmunity(new java.util.LinkedHashSet<>(resourceList(params, "effects")));
    }

    private static ResolvedEffect decodeEffectDuration(Map<String, String> params) {
        return new ResolvedEffect.EffectDuration(resourceList(params, "effects"),
                doubleParam(params, "multiplier", 1.0D));
    }

    private static ResolvedEffect decodeVisibility(Map<String, String> params) {
        double multiplier = doubleParam(params, "multiplier", 1.0D);
        int stillTicks = intParam(params, "still_ticks", 0);
        double stillMultiplier = doubleParam(params, "still_multiplier", multiplier);
        return new ResolvedEffect.Visibility(multiplier, stillTicks, stillMultiplier);
    }

    @Nullable
    private static ResolvedEffect.DamageFilter optionalFilter(Map<String, String> params) {
        String type = params.get("damage_type");
        String tag = params.get("damage_type_tag");
        String category = params.get("category");
        int selectors = (type != null ? 1 : 0) + (tag != null ? 1 : 0) + (category != null ? 1 : 0);
        if (selectors > 1) {
            throw new IllegalArgumentException("Damage filter cannot combine type, tag and category");
        }
        if (type != null) {
            return ResolvedEffect.DamageFilter.ofType(parseResource(type, "damage_type"));
        }
        if (tag != null) {
            String normalized = tag.startsWith("#") ? tag.substring(1) : tag;
            return ResolvedEffect.DamageFilter.ofTag(parseResource(normalized, "damage_type_tag"));
        }
        if (category != null) {
            try {
                return ResolvedEffect.DamageFilter.ofCategory(
                        ResolvedEffect.DamageFilter.Category.valueOf(category.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Unknown damage category " + category);
            }
        }
        return null;
    }

    private static List<ResourceLocation> resourceList(Map<String, String> params, String name) {
        String value = params.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required parameter " + name);
        }
        TreeSet<ResourceLocation> unique = new TreeSet<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                unique.add(parseResource(trimmed, name));
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("Parameter " + name + " has no entries");
        }
        return List.copyOf(unique);
    }

    private static ResourceLocation requiredResource(Map<String, String> params, String name) {
        String value = params.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required parameter " + name);
        }
        return parseResource(value, name);
    }

    private static ResourceLocation parseResource(String value, String name) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            throw new IllegalArgumentException("Invalid " + name + ": " + value);
        }
        return id;
    }

    private static double doubleParam(Map<String, String> params, String name, @Nullable Double fallback) {
        String value = params.get(name);
        if (value == null) {
            if (fallback != null) {
                return fallback;
            }
            throw new IllegalArgumentException("Missing required parameter " + name);
        }
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) {
                throw new IllegalArgumentException("Parameter " + name + " must be finite");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Parameter " + name + " is not a number: " + value);
        }
    }

    private static float floatParam(Map<String, String> params, String name, @Nullable Float fallback) {
        String value = params.get(name);
        if (value == null) {
            if (fallback != null) {
                return fallback;
            }
            throw new IllegalArgumentException("Missing required parameter " + name);
        }
        try {
            float parsed = Float.parseFloat(value);
            if (!Float.isFinite(parsed)) {
                throw new IllegalArgumentException("Parameter " + name + " must be finite");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Parameter " + name + " is not a number: " + value);
        }
    }

    private static int intParam(Map<String, String> params, String name, int fallback) {
        String value = params.get(name);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Parameter " + name + " is not an integer: " + value);
        }
    }

    private static boolean boolParam(Map<String, String> params, String name, boolean fallback) {
        String value = params.get(name);
        if (value == null) {
            return fallback;
        }
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("Parameter " + name + " is not a boolean: " + value);
    }

    private static AttributeModifier.Operation operationParam(Map<String, String> params, String name,
            AttributeModifier.Operation fallback) {
        String value = params.get(name);
        if (value == null) {
            return fallback;
        }
        try {
            return AttributeModifier.Operation.CODEC
                    .parse(JsonOps.INSTANCE, new JsonPrimitive(value))
                    .getOrThrow();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Parameter " + name + " is not a valid operation: " + value);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }

    @FunctionalInterface
    private interface EffectType {
        ResolvedEffect decode(Map<String, String> params);
    }
}
