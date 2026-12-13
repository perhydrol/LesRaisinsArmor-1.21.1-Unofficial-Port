package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitDefinitionTest {
    private static final ResourceLocation RULE = id("medical");

    @Test
    void defaultDefinitionRequiresAllFourPartsAndCarriesStateOnTheChestplate() {
        SuitDefinition definition = SuitDefinition.simple(ArmorSlots.HUMANOID,
                ArmorItem.Type.CHESTPLATE, List.of(effect()));
        assertEquals(4, definition.requiredParts().size());
        assertEquals(ArmorItem.Type.CHESTPLATE, definition.carrierSlot());
        assertTrue(definition.isComplete(RULE, allParts()));
        assertFalse(definition.isComplete(RULE, Map.of(ArmorItem.Type.HELMET, RULE,
                ArmorItem.Type.CHESTPLATE, RULE)));
    }

    @Test
    void carrierMustBeARequiredPart() {
        assertThrows(IllegalArgumentException.class, () -> SuitDefinition.simple(
                List.of(ArmorItem.Type.HELMET), ArmorItem.Type.CHESTPLATE, List.of(effect())));
    }

    @Test
    void duplicatePartsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SuitDefinition.simple(
                List.of(ArmorItem.Type.HELMET, ArmorItem.Type.HELMET), ArmorItem.Type.HELMET,
                List.of(effect())));
    }

    @Test
    void emptyEffectsAreAllowed() {
        SuitDefinition definition = SuitDefinition.simple(List.of(ArmorItem.Type.HELMET), ArmorItem.Type.HELMET,
                List.of());
        assertTrue(definition.effects().isEmpty());
    }

    @Test
    void acceptedSuitsAllowMixedAppearanceOnlyForConfiguredSlots() {
        Map<ArmorItem.Type, List<ResourceLocation>> accepts = Map.of(
                ArmorItem.Type.HELMET, List.of(id("a"), id("b")),
                ArmorItem.Type.CHESTPLATE, List.of(id("b")));
        SuitDefinition definition = new SuitDefinition(
                List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE), ArmorItem.Type.CHESTPLATE,
                List.of(effect()), accepts, 10, "test");
        assertTrue(definition.accepts(RULE, ArmorItem.Type.HELMET, id("a")));
        assertTrue(definition.accepts(RULE, ArmorItem.Type.CHESTPLATE, id("b")));
        assertFalse(definition.accepts(RULE, ArmorItem.Type.CHESTPLATE, id("a")));
        assertTrue(definition.isComplete(RULE, Map.of(ArmorItem.Type.HELMET, id("a"),
                ArmorItem.Type.CHESTPLATE, id("b"))));
    }

    @Test
    void invalidExclusiveGroupAndPriorityAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SuitDefinition(
                ArmorSlots.HUMANOID, ArmorItem.Type.CHESTPLATE, List.of(), Map.of(), 0, "Bad Group"));
        assertThrows(IllegalArgumentException.class, () -> new SuitDefinition(
                ArmorSlots.HUMANOID, ArmorItem.Type.CHESTPLATE, List.of(), Map.of(), 1001, ""));
    }

    private static Map<ArmorItem.Type, ResourceLocation> allParts() {
        return Map.of(ArmorItem.Type.HELMET, RULE, ArmorItem.Type.CHESTPLATE, RULE,
                ArmorItem.Type.LEGGINGS, RULE, ArmorItem.Type.BOOTS, RULE);
    }

    private static EffectSpec effect() {
        return new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                Map.of("attribute", "minecraft:generic.armor", "amount", "1"));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("lrarmor", path);
    }
}
