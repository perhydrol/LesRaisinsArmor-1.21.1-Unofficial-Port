package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.equipment.AttributeDiff;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttributeDiffTest {
    private static final ResourceLocation ARMOR = id("minecraft", "generic.armor");

    @Test
    void unchangedDesiredSetProducesNoRemoval() {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> current = new LinkedHashMap<>();
        current.put(id("lrarmor", "a"), desired("a", 2));
        assertTrue(AttributeDiff.removals(current, current).isEmpty());
    }

    @Test
    void removingOneSourceKeepsTheOtherSource() {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> previous = new LinkedHashMap<>();
        previous.put(id("lrarmor", "a"), desired("a", 2));
        previous.put(id("lrarmor", "b"), desired("b", 3));
        Map<ResourceLocation, AttributeDiff.AttributeDesired> next = new LinkedHashMap<>();
        next.put(id("lrarmor", "a"), desired("a", 2));

        List<AttributeDiff.AttributeDesired> removals = AttributeDiff.removals(previous, next);
        assertEquals(1, removals.size());
        assertEquals(id("lrarmor", "b"), removals.get(0).modifierId());
    }

    @Test
    void changedValueIsOneRemovalAndTheManagerReaddsAgainstTheLiveInstance() {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> previous = Map.of(id("lrarmor", "a"), desired("a", 2));
        Map<ResourceLocation, AttributeDiff.AttributeDesired> next = Map.of(id("lrarmor", "a"), desired("a", 4));
        List<AttributeDiff.AttributeDesired> removals = AttributeDiff.removals(previous, next);
        assertEquals(1, removals.size());
        assertEquals(4.0D, next.get(id("lrarmor", "a")).amount());
    }

    @Test
    void duplicateEffectSourcesUseDifferentModifierIds() {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> previous = new LinkedHashMap<>();
        previous.put(id("lrarmor", "plugin/slot_a"), desired("plugin/slot_a", 2));
        previous.put(id("lrarmor", "plugin/slot_b"), desired("plugin/slot_b", 2));
        Map<ResourceLocation, AttributeDiff.AttributeDesired> next = Map.of(
                id("lrarmor", "plugin/slot_a"), desired("plugin/slot_a", 2));
        assertEquals(1, AttributeDiff.removals(previous, next).size());
    }

    private static AttributeDiff.AttributeDesired desired(String path, double amount) {
        return new AttributeDiff.AttributeDesired(id("lrarmor", path), ARMOR, amount,
                AttributeModifier.Operation.ADD_VALUE);
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
