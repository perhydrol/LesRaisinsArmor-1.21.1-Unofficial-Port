package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectTypesTest {
    @Test
    void attributeParametersAreValidatedAndDecoded() {
        ResolvedEffect.Attribute attribute = assertInstanceOf(ResolvedEffect.Attribute.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2.5"))).getOrThrow());
        assertEquals(2.5D, attribute.amount());
        assertEquals(TestDefinitions.id("minecraft", "generic.armor"), attribute.attribute());
    }

    @Test
    void unknownAttributeIsAnError() {
        var result = EffectTypes.resolve(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                Map.of("attribute", "lrarmor:missing", "amount", "2")));
        assertTrue(result.error().isPresent());
        assertTrue(result.error().orElseThrow().message().contains("Unknown attribute"));
    }

    @Test
    void damageRatioMustStayWithinUnitInterval() {
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "damage",
                Map.of("ratio", "1.5"))).error().isPresent());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "damage",
                Map.of("ratio", "-0.1"))).error().isPresent());
    }

    @Test
    void damageTagAcceptsHashPrefixAndTypeAndTagCannotMix() {
        ResolvedEffect.DamageReduction tagged = assertInstanceOf(ResolvedEffect.DamageReduction.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "damage",
                        Map.of("ratio", "0.2", "damage_type_tag", "#minecraft:is_projectile"))).getOrThrow());
        assertEquals(TestDefinitions.id("minecraft", "is_projectile"), tagged.filter().tag());

        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "damage",
                Map.of("ratio", "0.2", "damage_type", "minecraft:mob_attack",
                        "damage_type_tag", "#minecraft:is_projectile"))).error().isPresent());
    }

    @Test
    void rescueDefaultsMatchTheOldGameplayValues() {
        ResolvedEffect.Rescue rescue = assertInstanceOf(ResolvedEffect.Rescue.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.RESCUE, "rescue", Map.of())).getOrThrow());
        assertEquals(0.3F, rescue.threshold());
        assertEquals(600, rescue.cooldownTicks());
        assertEquals(100, rescue.regenerationDuration());
        assertEquals(3, rescue.regenerationAmplifier());
    }

    @Test
    void resultIsCachedUntilExplicitlyCleared() {
        EffectSpec spec = new EffectSpec(EffectTypes.RESCUE, "rescue", Map.of("threshold", "0.4"));
        ResolvedEffect first = EffectTypes.resolve(spec).getOrThrow();
        ResolvedEffect second = EffectTypes.resolve(spec).getOrThrow();
        assertEquals(first, second);
        EffectTypes.clearCache();
        assertEquals(first, EffectTypes.resolve(spec).getOrThrow());
    }
}
