package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SmokeTest {
    @Test
    void definitionsCanBeBuiltWithoutARegistry() {
        SuitDefinition suit = SuitDefinition.simple(List.of(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE),
                net.minecraft.world.item.ArmorItem.Type.CHESTPLATE,
                List.of(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"))));
        assertEquals(1, suit.effects().size());
    }
}
