package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitDefinitionTest {
    @Test
    void defaultDefinitionRequiresAllFourPartsAndCarriesStateOnTheChestplate() {
        SuitDefinition definition = new SuitDefinition(ArmorSlots.HUMANOID, ArmorItem.Type.CHESTPLATE,
                List.of(effect()));
        assertEquals(4, definition.requiredParts().size());
        assertEquals(ArmorItem.Type.CHESTPLATE, definition.carrierSlot());
        assertTrue(definition.isComplete(Set.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)));
        assertFalse(definition.isComplete(Set.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE)));
    }

    @Test
    void carrierMustBeARequiredPart() {
        assertThrows(IllegalArgumentException.class, () -> new SuitDefinition(
                List.of(ArmorItem.Type.HELMET), ArmorItem.Type.CHESTPLATE, List.of(effect())));
    }

    @Test
    void duplicatePartsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SuitDefinition(
                List.of(ArmorItem.Type.HELMET, ArmorItem.Type.HELMET), ArmorItem.Type.HELMET,
                List.of(effect())));
    }

    @Test
    void emptyEffectsAreAllowed() {
        SuitDefinition definition = new SuitDefinition(List.of(ArmorItem.Type.HELMET), ArmorItem.Type.HELMET,
                List.of());
        assertTrue(definition.effects().isEmpty());
    }

    private static EffectSpec effect() {
        return new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                Map.of("attribute", "minecraft:generic.armor", "amount", "1"));
    }
}
