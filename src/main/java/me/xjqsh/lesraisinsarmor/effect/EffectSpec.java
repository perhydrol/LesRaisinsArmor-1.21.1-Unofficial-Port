package me.xjqsh.lesraisinsarmor.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A data-pack supplied effect entry: the code-side effect type, a stable key inside its owner
 * definition and the string parameters consumed by that type. The key, not the list position or
 * the type alone, identifies the contribution.
 */
public record EffectSpec(ResourceLocation type, String key, Map<String, String> params) {
    public static final int MAX_PARAMS = 16;
    public static final int MAX_KEY_LENGTH = 32;
    public static final int MAX_PARAM_KEY_LENGTH = 32;
    public static final int MAX_PARAM_VALUE_LENGTH = 128;

    public static final Codec<EffectSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(EffectSpec::type),
            Codec.STRING.optionalFieldOf("id", "").forGetter(EffectSpec::key),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("params", Map.of())
                    .forGetter(EffectSpec::params))
            .apply(instance, EffectSpec::new));

    public EffectSpec {
        if (type == null) {
            throw new IllegalArgumentException("Effect type must not be null");
        }
        if (key == null || key.isBlank()) {
            key = type.getPath();
        }
        if (!key.matches("[a-z0-9_]+") || key.length() > MAX_KEY_LENGTH) {
            throw new IllegalArgumentException("Invalid effect key: " + key);
        }
        if (params == null || params.size() > MAX_PARAMS) {
            throw new IllegalArgumentException("Effect parameter count exceeds " + MAX_PARAMS);
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String paramKey = entry.getKey();
            String value = entry.getValue();
            if (paramKey == null || paramKey.isBlank() || paramKey.length() > MAX_PARAM_KEY_LENGTH
                    || value == null || value.length() > MAX_PARAM_VALUE_LENGTH) {
                throw new IllegalArgumentException("Invalid effect parameter: " + entry);
            }
            copy.put(paramKey, value);
        }
        params = Collections.unmodifiableMap(copy);
    }

    public static EffectSpec plugin(ResourceLocation behavior, Map<String, String> params) {
        String key = behavior.getPath().replaceAll("[^a-z0-9_]", "_");
        return new EffectSpec(behavior, key, params);
    }

    public static void validateList(List<EffectSpec> effects, String owner) {
        if (effects == null) {
            throw new IllegalArgumentException("Effect list must not be null for " + owner);
        }
        List<String> keys = effects.stream().map(EffectSpec::key).toList();
        if (keys.stream().distinct().count() != keys.size()) {
            throw new IllegalArgumentException("Duplicate effect key in " + owner + ": " + keys);
        }
    }
}
