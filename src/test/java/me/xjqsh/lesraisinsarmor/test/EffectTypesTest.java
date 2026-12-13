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
    void newGenericEffectsDecodeWithBoundedDefaults() {
        ResolvedEffect.Scan scan = assertInstanceOf(ResolvedEffect.Scan.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.SCAN, "scan", Map.of())).getOrThrow());
        assertEquals(12.0F, scan.radius());
        assertEquals(100, scan.durationTicks());
        assertEquals(600, scan.cooldownTicks());
        assertEquals(2, scan.durabilityCost());

        ResolvedEffect.Exposure exposure = assertInstanceOf(ResolvedEffect.Exposure.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.EXPOSURE, "exposure",
                        Map.of("ticks", "100", "on_attack", "true"))).getOrThrow());
        assertTrue(exposure.onAttack());
        assertTrue(exposure.onHurt());

        ResolvedEffect.StepSilence silence = assertInstanceOf(ResolvedEffect.StepSilence.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.STEP_SILENCE, "step",
                        Map.of("sneak_only", "true"))).getOrThrow());
        assertEquals(ResolvedEffect.StepSilence.Mode.SNEAK_ONLY, silence.mode());

        ResolvedEffect.Visibility visibility = assertInstanceOf(ResolvedEffect.Visibility.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.VISIBILITY, "hidden",
                        Map.of("multiplier", "0.75", "still_ticks", "40",
                                "still_multiplier", "0.35"))).getOrThrow());
        assertEquals(0.75D, visibility.multiplier());
        assertEquals(40, visibility.stillTicks());
        assertEquals(0.35D, visibility.stillMultiplier());
    }

    @Test
    void effectListsAllowUnknownOptionalIdsAndRejectEmptyLists() {
        ResolvedEffect.EffectImmunity immunity = assertInstanceOf(ResolvedEffect.EffectImmunity.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.EFFECT_IMMUNITY, "immune",
                        Map.of("effects", "spore:mycelium_ef,minecraft:poison"))).getOrThrow());
        assertEquals(2, immunity.effects().size());
        ResolvedEffect.EffectDuration duration = assertInstanceOf(ResolvedEffect.EffectDuration.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.EFFECT_DURATION, "duration",
                        Map.of("effects", "minecraft:poison", "multiplier", "0.5"))).getOrThrow());
        assertEquals(0.5D, duration.multiplier());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.EFFECT_IMMUNITY, "immune",
                Map.of("effects", ""))).error().isPresent());
    }

    @Test
    void damageCategoryAndImmunityFiltersAreValidated() {
        ResolvedEffect.DamageReduction bullet = assertInstanceOf(ResolvedEffect.DamageReduction.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bullet",
                        Map.of("ratio", "0.2", "category", "bullet"))).getOrThrow());
        assertEquals(ResolvedEffect.DamageFilter.Category.BULLET, bullet.filter().category());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bad",
                Map.of("ratio", "0.2", "category", "not_a_category"))).error().isPresent());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_IMMUNITY, "immune",
                Map.of())).error().isPresent());
        ResolvedEffect.DamageImmunity immunity = assertInstanceOf(ResolvedEffect.DamageImmunity.class,
                EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_IMMUNITY, "immune",
                        Map.of("damage_type", "minecraft:hot_floor"))).getOrThrow());
        assertTrue(immunity.matches(new me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile(
                TestDefinitions.id("minecraft", "hot_floor"), java.util.Set.of())));
    }

    @Test
    void vulnerabilityAndExhaustionRejectInvalidValues() {
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_VULNERABILITY, "v",
                Map.of("ratio", "-0.1"))).error().isPresent());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.DAMAGE_VULNERABILITY, "v",
                Map.of("ratio", "11"))).error().isPresent());
        assertTrue(EffectTypes.resolve(new EffectSpec(EffectTypes.EXHAUSTION, "e",
                Map.of("general", "11"))).error().isPresent());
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
