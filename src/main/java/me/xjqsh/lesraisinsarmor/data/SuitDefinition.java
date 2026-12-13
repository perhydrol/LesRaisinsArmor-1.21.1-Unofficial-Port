package me.xjqsh.lesraisinsarmor.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import net.minecraft.world.item.ArmorItem;

import java.util.List;
import java.util.Set;

/**
 * One synchronized data-pack registry entry of {@code lrarmor:suit}. The registry key is the suit
 * identity; this value only describes completion requirements, the state carrier slot and the
 * effects contributed once while the set is complete.
 */
public record SuitDefinition(
        List<ArmorItem.Type> requiredParts,
        ArmorItem.Type carrierSlot,
        List<EffectSpec> effects) {

    public static final int MAX_EFFECTS = 8;

    public static final Codec<SuitDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ArmorItem.Type.CODEC.listOf().optionalFieldOf("required_parts", ArmorSlots.HUMANOID)
                    .forGetter(SuitDefinition::requiredParts),
            ArmorItem.Type.CODEC.optionalFieldOf("carrier_slot", ArmorItem.Type.CHESTPLATE)
                    .forGetter(SuitDefinition::carrierSlot),
            EffectSpec.CODEC.listOf().optionalFieldOf("effects", List.of())
                    .forGetter(SuitDefinition::effects))
            .apply(instance, SuitDefinition::new));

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
        requiredParts = List.copyOf(requiredParts);
        effects = List.copyOf(effects);
    }

    public boolean isComplete(Set<ArmorItem.Type> parts) {
        return parts.containsAll(requiredParts);
    }
}
