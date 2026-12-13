package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.item.ArmorModifierIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ArmorModifierIdsTest {
    private static final ResourceLocation ATTRIBUTE = TestDefinitions.id("minecraft", "generic.armor");

    @Test
    void eachSourceKindAndPluginSlotGetsADistinctModifierId() {
        EffectSource.Innate innate = new EffectSource.Innate(ArmorItem.Type.CHESTPLATE,
                TestDefinitions.id("medical_chestplate"), "armor");
        EffectSource.Suit suit = new EffectSource.Suit(TestDefinitions.id("medical"),
                ArmorItem.Type.CHESTPLATE, "armor");
        EffectSource.Plugin main = new EffectSource.Plugin(ArmorItem.Type.CHESTPLATE, "main",
                TestDefinitions.id("medical_chestplate"), TestDefinitions.id("test_plugin"), "armor");
        EffectSource.Plugin aux = new EffectSource.Plugin(ArmorItem.Type.CHESTPLATE, "aux",
                TestDefinitions.id("medical_chestplate"), TestDefinitions.id("test_plugin"), "armor");

        Set<ResourceLocation> ids = new HashSet<>();
        ids.add(ArmorModifierIds.effect(innate, ATTRIBUTE));
        ids.add(ArmorModifierIds.effect(suit, ATTRIBUTE));
        ids.add(ArmorModifierIds.effect(main, ATTRIBUTE));
        ids.add(ArmorModifierIds.effect(aux, ATTRIBUTE));
        assertEquals(4, ids.size());
    }

    @Test
    void attributeNamespaceIsPartOfTheId() {
        EffectSource.Innate innate = new EffectSource.Innate(ArmorItem.Type.CHESTPLATE,
                TestDefinitions.id("medical_chestplate"), "armor");
        assertNotEquals(
                ArmorModifierIds.effect(innate, TestDefinitions.id("minecraft", "generic.armor")),
                ArmorModifierIds.effect(innate, TestDefinitions.id("example", "generic.armor")));
    }

    @Test
    void sameSourceAndAttributeAreStable() {
        EffectSource.Suit suit = new EffectSource.Suit(TestDefinitions.id("medical"),
                ArmorItem.Type.CHESTPLATE, "armor");
        assertEquals(ArmorModifierIds.effect(suit, ATTRIBUTE), ArmorModifierIds.effect(suit, ATTRIBUTE));
    }
}
