package me.xjqsh.lesraisinsarmor.equipment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pure removal diff between the previous and the desired dynamic modifier set. Additions are
 * decided by the manager against the live attribute instance, so this class never needs to guess
 * whether an unchanged cache entry is still present.
 */
public final class AttributeDiff {
    private AttributeDiff() {
    }

    public record AttributeDesired(ResourceLocation modifierId, ResourceLocation attribute, double amount,
            AttributeModifier.Operation operation) {
    }

    public static List<AttributeDesired> removals(Map<ResourceLocation, AttributeDesired> previous,
            Map<ResourceLocation, AttributeDesired> desired) {
        List<AttributeDesired> removals = new ArrayList<>();
        previous.forEach((id, old) -> {
            if (!old.equals(desired.get(id))) {
                removals.add(old);
            }
        });
        removals.sort(Comparator.comparing(AttributeDesired::modifierId));
        return List.copyOf(removals);
    }
}
