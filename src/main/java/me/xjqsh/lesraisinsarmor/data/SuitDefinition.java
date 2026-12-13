package me.xjqsh.lesraisinsarmor.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One synchronized data-pack registry entry of {@code lrarmor:suit}. The registry key is the rule
 * identity; this value describes which appearance suits and slots satisfy it, which slot carries
 * runtime state and which effects the winning rule contributes.
 *
 * <p>{@code accepted_suits} is optional. When absent, every required slot only accepts the rule's
 * own registry path, preserving the old same-suit behavior. Mixed rules list every required slot
 * explicitly. A rule with a non-empty {@code exclusive_group} competes with other complete rules in
 * the same group; only the highest priority rule contributes effects.</p>
 */
public record SuitDefinition(
        List<ArmorItem.Type> requiredParts,
        ArmorItem.Type carrierSlot,
        List<EffectSpec> effects,
        Map<ArmorItem.Type, List<ResourceLocation>> acceptedSuits,
        int priority,
        String exclusiveGroup) {

    public static final int MAX_EFFECTS = 8;
    public static final int MAX_PRIORITY = 1000;
    public static final int MAX_GROUP_LENGTH = 32;

    public static final Codec<SuitDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ArmorItem.Type.CODEC.listOf().optionalFieldOf("required_parts", ArmorSlots.HUMANOID)
                    .forGetter(SuitDefinition::requiredParts),
            ArmorItem.Type.CODEC.optionalFieldOf("carrier_slot", ArmorItem.Type.CHESTPLATE)
                    .forGetter(SuitDefinition::carrierSlot),
            EffectSpec.CODEC.listOf().optionalFieldOf("effects", List.of())
                    .forGetter(SuitDefinition::effects),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf())
                    .optionalFieldOf("accepted_suits", Map.of())
                    .forGetter(SuitDefinition::acceptedSuitsRaw),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(SuitDefinition::priority),
            Codec.STRING.optionalFieldOf("exclusive_group", "").forGetter(SuitDefinition::exclusiveGroup))
            .apply(instance, SuitDefinition::fromRaw));

    public SuitDefinition {
        if (requiredParts == null || requiredParts.isEmpty() || requiredParts.size() > ArmorSlots.HUMANOID.size()) {
            throw new IllegalArgumentException("Suit definition requires between 1 and 4 parts");
        }
        if (requiredParts.contains(ArmorItem.Type.BODY)) {
            throw new IllegalArgumentException("BODY is not a supported suit part");
        }
        if (requiredParts.stream().distinct().count() != requiredParts.size()) {
            throw new IllegalArgumentException("Duplicate suit part: " + requiredParts);
        }
        if (carrierSlot == null || carrierSlot == ArmorItem.Type.BODY || !requiredParts.contains(carrierSlot)) {
            throw new IllegalArgumentException("Suit carrier slot must be one of the required parts: " + carrierSlot);
        }
        if (effects == null || effects.size() > MAX_EFFECTS) {
            throw new IllegalArgumentException("Suit effect count exceeds " + MAX_EFFECTS);
        }
        EffectSpec.validateList(effects, "suit");
        if (acceptedSuits == null) {
            throw new IllegalArgumentException("Suit accepted_suits must not be null");
        }
        Map<ArmorItem.Type, List<ResourceLocation>> acceptedCopy = new LinkedHashMap<>();
        for (Map.Entry<ArmorItem.Type, List<ResourceLocation>> entry : acceptedSuits.entrySet()) {
            ArmorItem.Type slot = entry.getKey();
            List<ResourceLocation> suits = entry.getValue();
            if (slot == null || !requiredParts.contains(slot) || suits == null || suits.isEmpty()
                    || suits.size() > 16) {
                throw new IllegalArgumentException("Invalid accepted_suits entry for " + slot);
            }
            if (suits.stream().distinct().count() != suits.size()) {
                throw new IllegalArgumentException("Duplicate accepted suit for " + slot);
            }
            acceptedCopy.put(slot, List.copyOf(suits));
        }
        if (priority < -MAX_PRIORITY || priority > MAX_PRIORITY) {
            throw new IllegalArgumentException("Suit priority is outside the supported range");
        }
        if (exclusiveGroup == null || exclusiveGroup.length() > MAX_GROUP_LENGTH
                || !exclusiveGroup.isEmpty() && !exclusiveGroup.matches("[a-z0-9_.-]+")) {
            throw new IllegalArgumentException("Invalid suit exclusive group: " + exclusiveGroup);
        }
        requiredParts = List.copyOf(requiredParts);
        effects = List.copyOf(effects);
        acceptedSuits = Collections.unmodifiableMap(acceptedCopy);
    }

    public static SuitDefinition simple(List<ArmorItem.Type> requiredParts, ArmorItem.Type carrierSlot,
            List<EffectSpec> effects) {
        return new SuitDefinition(requiredParts, carrierSlot, effects, Map.of(), 0, "");
    }

    /**
     * Returns the accepted appearance suits for a slot. An empty accepted map falls back to the
     * rule identity, which is the historical same-suit rule.
     */
    public List<ResourceLocation> acceptedFor(ResourceLocation ruleId, ArmorItem.Type slot) {
        List<ResourceLocation> explicit = acceptedSuits.get(slot);
        return explicit != null ? explicit : List.of(ruleId);
    }

    public boolean accepts(ResourceLocation ruleId, ArmorItem.Type slot, ResourceLocation appearanceSuit) {
        return acceptedFor(ruleId, slot).contains(appearanceSuit);
    }

    public boolean isComplete(ResourceLocation ruleId, Map<ArmorItem.Type, ResourceLocation> appearanceBySlot) {
        for (ArmorItem.Type part : requiredParts) {
            ResourceLocation appearance = appearanceBySlot.get(part);
            if (appearance == null || !accepts(ruleId, part, appearance)) {
                return false;
            }
        }
        return true;
    }

    /** Codec-facing representation with string slot keys. */
    private Map<String, List<ResourceLocation>> acceptedSuitsRaw() {
        if (acceptedSuits.isEmpty()) {
            return Map.of();
        }
        Map<String, List<ResourceLocation>> raw = new LinkedHashMap<>();
        acceptedSuits.forEach((slot, suits) -> raw.put(slot.getName(), suits));
        return raw;
    }

    private static SuitDefinition fromRaw(List<ArmorItem.Type> requiredParts, ArmorItem.Type carrierSlot,
            List<EffectSpec> effects, Map<String, List<ResourceLocation>> acceptedSuits, int priority,
            String exclusiveGroup) {
        Map<ArmorItem.Type, List<ResourceLocation>> parsed = new LinkedHashMap<>();
        for (Map.Entry<String, List<ResourceLocation>> entry : acceptedSuits.entrySet()) {
            ArmorItem.Type slot = ArmorSlots.byName(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Unknown accepted_suits slot: " + entry.getKey()));
            parsed.put(slot, entry.getValue());
        }
        return new SuitDefinition(requiredParts, carrierSlot, effects, parsed, priority,
                exclusiveGroup == null ? "" : exclusiveGroup);
    }
}
