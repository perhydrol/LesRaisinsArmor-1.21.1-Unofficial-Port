package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.RawArmor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitRuleTest {
    private static final List<ArmorItem.Type> ALL = List.of(ArmorItem.Type.HELMET,
            ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);
    private static final EffectSpec EFFECT = new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
            Map.of("attribute", "minecraft:generic.armor", "amount", "1"));

    @Test
    void mixedRuleAcceptsBothAppearanceSuitsAndWinsAgainstNoHigherRule() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .armor("b_chest", "b", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EFFECT))
                .armor("a_legs", "a", ArmorItem.Type.LEGGINGS, List.of("main"), List.of(EFFECT))
                .armor("b_boots", "b", ArmorItem.Type.BOOTS, List.of("main"), List.of(EFFECT))
                .suit("mixed", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("a"), id("b"))), 10, "group"));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("a_helmet", ArmorItem.Type.HELMET),
                raw("b_chest", ArmorItem.Type.CHESTPLATE),
                raw("a_legs", ArmorItem.Type.LEGGINGS),
                raw("b_boots", ArmorItem.Type.BOOTS)), definitions);
        EquipmentSnapshot.SuitStatus status = snapshot.suit(id("mixed")).orElseThrow();
        assertTrue(status.complete());
        assertTrue(status.winner());
        assertEquals(4, status.parts().size());
    }

    @Test
    void mixedRuleWithMissingPartStaysIncomplete() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .armor("b_chest", "b", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EFFECT))
                .armor("a_legs", "a", ArmorItem.Type.LEGGINGS, List.of("main"), List.of(EFFECT))
                .suit("mixed", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("a"), id("b"))), 10, "group"));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("a_helmet", ArmorItem.Type.HELMET),
                raw("b_chest", ArmorItem.Type.CHESTPLATE),
                raw("a_legs", ArmorItem.Type.LEGGINGS)), definitions);
        EquipmentSnapshot.SuitStatus status = snapshot.suit(id("mixed")).orElseThrow();
        assertFalse(status.complete());
        assertFalse(status.winner());
        assertEquals(3, status.parts().size());
    }

    @Test
    void highestPriorityRuleWinsInsideExclusiveGroup() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .armor("a_chest", "a", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EFFECT))
                .armor("a_legs", "a", ArmorItem.Type.LEGGINGS, List.of("main"), List.of(EFFECT))
                .armor("a_boots", "a", ArmorItem.Type.BOOTS, List.of("main"), List.of(EFFECT))
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .armor("b_chest", "b", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EFFECT))
                .armor("b_legs", "b", ArmorItem.Type.LEGGINGS, List.of("main"), List.of(EFFECT))
                .armor("b_boots", "b", ArmorItem.Type.BOOTS, List.of("main"), List.of(EFFECT))
                .suit("low", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("a"), id("b"))), 10, "group"))
                .suit("high", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("b"))), 20, "group"));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("b_helmet", ArmorItem.Type.HELMET),
                raw("b_chest", ArmorItem.Type.CHESTPLATE),
                raw("b_legs", ArmorItem.Type.LEGGINGS),
                raw("b_boots", ArmorItem.Type.BOOTS)), definitions);
        assertTrue(snapshot.suit(id("low")).orElseThrow().complete());
        assertTrue(snapshot.suit(id("high")).orElseThrow().complete());
        assertFalse(snapshot.suit(id("low")).orElseThrow().winner());
        assertTrue(snapshot.suit(id("high")).orElseThrow().winner());
    }

    @Test
    void equalPriorityTieIsStableAndReported() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .armor("a_chest", "a", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EFFECT))
                .armor("a_legs", "a", ArmorItem.Type.LEGGINGS, List.of("main"), List.of(EFFECT))
                .armor("a_boots", "a", ArmorItem.Type.BOOTS, List.of("main"), List.of(EFFECT))
                .suit("bbb", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("a"))), 10, "group"))
                .suit("aaa", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT),
                        accepts(List.of(id("a"))), 10, "group"));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("a_helmet", ArmorItem.Type.HELMET),
                raw("a_chest", ArmorItem.Type.CHESTPLATE),
                raw("a_legs", ArmorItem.Type.LEGGINGS),
                raw("a_boots", ArmorItem.Type.BOOTS)), definitions);
        assertTrue(snapshot.suit(id("aaa")).orElseThrow().winner());
        assertFalse(snapshot.suit(id("bbb")).orElseThrow().winner());
        assertTrue(snapshot.problems().stream().anyMatch(problem -> problem.contains("priority tie")));
    }

    @Test
    void incompleteRuleNeverContributesEvenIfItIsTheOnlyRule() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "only", ArmorItem.Type.HELMET, List.of("main"), List.of(EFFECT))
                .suit("only", SuitDefinition.simple(ALL, ArmorItem.Type.CHESTPLATE, List.of(EFFECT)));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("a_helmet", ArmorItem.Type.HELMET)), definitions);
        EquipmentSnapshot.SuitStatus status = snapshot.suit(id("only")).orElseThrow();
        assertFalse(status.complete());
        assertFalse(status.winner());
        assertFalse(status.contributes());
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> accepts(List<ResourceLocation> suits) {
        return Map.of(ArmorItem.Type.HELMET, suits, ArmorItem.Type.CHESTPLATE, suits,
                ArmorItem.Type.LEGGINGS, suits, ArmorItem.Type.BOOTS, suits);
    }

    private static RawArmor raw(String item, ArmorItem.Type slot) {
        return new RawArmor(slot, TestDefinitions.id(item), List.of());
    }

    private static ResourceLocation id(String path) {
        return TestDefinitions.id(path);
    }
}
