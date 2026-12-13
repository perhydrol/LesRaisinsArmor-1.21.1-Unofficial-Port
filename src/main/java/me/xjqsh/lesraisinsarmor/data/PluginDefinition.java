package me.xjqsh.lesraisinsarmor.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One generated or datapack-provided entry of {@code lrarmor:plugin}. The behavior ID names a
 * code-supported effect type; {@code params} carries behavior-specific values as strings.
 */
public record PluginDefinition(
        ResourceLocation behavior,
        Map<String, String> params,
        List<String> compatibleSlots,
        List<String> compatibleSuits,
        List<ArmorItem.Type> compatibleParts) {

    public static final int MAX_PARAMS = 16;
    public static final int MAX_LIST_VALUES = 16;
    public static final int MAX_PARAM_KEY_LENGTH = 32;
    public static final int MAX_PARAM_VALUE_LENGTH = 128;

    public static final Codec<PluginDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("behavior").forGetter(PluginDefinition::behavior),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("params", Map.of())
                    .forGetter(PluginDefinition::params),
            Codec.STRING.listOf().optionalFieldOf("compatible_slots", List.of())
                    .forGetter(PluginDefinition::compatibleSlots),
            Codec.STRING.listOf().optionalFieldOf("compatible_suits", List.of())
                    .forGetter(PluginDefinition::compatibleSuits),
            ArmorItem.Type.CODEC.listOf().optionalFieldOf("compatible_parts", List.of())
                    .forGetter(PluginDefinition::compatibleParts))
            .apply(instance, PluginDefinition::new));

    public PluginDefinition {
        if (behavior == null) {
            throw new IllegalArgumentException("Plugin behavior must not be null");
        }
        if (params == null || params.size() > MAX_PARAMS) {
            throw new IllegalArgumentException("Plugin parameter count exceeds " + MAX_PARAMS);
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                    || entry.getKey().length() > MAX_PARAM_KEY_LENGTH
                    || entry.getValue() == null
                    || entry.getValue().length() > MAX_PARAM_VALUE_LENGTH) {
                throw new IllegalArgumentException("Invalid plugin parameter: " + entry);
            }
            copy.put(entry.getKey(), entry.getValue());
        }
        if (compatibleSlots == null || compatibleSlots.size() > MAX_LIST_VALUES
                || compatibleSuits == null || compatibleSuits.size() > MAX_LIST_VALUES
                || compatibleParts == null || compatibleParts.size() > MAX_LIST_VALUES) {
            throw new IllegalArgumentException("Plugin compatibility lists are null or too large");
        }
        for (String slot : compatibleSlots) {
            if (!ArmorDefinition.isValidSlotId(slot)) {
                throw new IllegalArgumentException("Invalid compatible plugin slot: " + slot);
            }
        }
        for (String suit : compatibleSuits) {
            if (SuitId.tryParse(suit) == null) {
                throw new IllegalArgumentException("Invalid compatible suit: " + suit);
            }
        }
        if (compatibleParts.contains(ArmorItem.Type.BODY)) {
            throw new IllegalArgumentException("BODY is not a supported plugin armor part");
        }
        params = Collections.unmodifiableMap(copy);
        compatibleSlots = List.copyOf(compatibleSlots);
        compatibleSuits = List.copyOf(compatibleSuits);
        compatibleParts = List.copyOf(compatibleParts);
    }

    public EffectSpec effect() {
        return EffectSpec.plugin(behavior, params);
    }

    public boolean appliesTo(ArmorDefinition armor, String pluginSlot) {
        return (compatibleSlots.isEmpty() || compatibleSlots.contains(pluginSlot))
                && (compatibleSuits.isEmpty() || compatibleSuits.stream()
                        .map(SuitId::parse)
                        .anyMatch(armor.suitId()::equals))
                && (compatibleParts.isEmpty() || compatibleParts.contains(armor.slot()));
    }
}
