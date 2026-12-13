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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Code-side effect type registry. Data packs can only reference these IDs; they cannot supply a
 * Java class name. Parameter decoding is centralized here so armor, suit and plugin definitions
 * share the same validation and error messages. Decoded specs are cached because the same static
 * definitions are resolved on every 10-tick refresh and every damage event.
 */
public final class EffectTypes {
    public static final ResourceLocation ATTRIBUTE = id("attribute");
    public static final ResourceLocation DAMAGE_REDUCTION = id("damage_reduction");
    public static final ResourceLocation RESCUE = id("rescue");

    private static final double MAX_ATTRIBUTE_AMOUNT = 10_000.0D;
    private static final int MAX_CACHED_SPECS = 1024;
    private static final Map<ResourceLocation, EffectType> TYPES = new LinkedHashMap<>();
    private static final Map<EffectSpec, DataResult<ResolvedEffect>> CACHE = new ConcurrentHashMap<>();

    static {
        register(ATTRIBUTE, EffectTypes::decodeAttribute);
        register(DAMAGE_REDUCTION, EffectTypes::decodeDamageReduction);
        register(RESCUE, EffectTypes::decodeRescue);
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
        String type = params.get("damage_type");
        String tag = params.get("damage_type_tag");
        if (type != null && tag != null) {
            throw new IllegalArgumentException("damage_reduction cannot use both damage_type and damage_type_tag");
        }
        ResolvedEffect.DamageFilter filter = null;
        if (type != null) {
            filter = ResolvedEffect.DamageFilter.ofType(parseResource(type, "damage_type"));
        } else if (tag != null) {
            String normalized = tag.startsWith("#") ? tag.substring(1) : tag;
            filter = ResolvedEffect.DamageFilter.ofTag(parseResource(normalized, "damage_type_tag"));
        }
        return new ResolvedEffect.DamageReduction(ratio, filter);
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
