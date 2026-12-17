package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.test.TestDefinitions;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectIdentityTest {
    @Test
    void everyExistingEffectTypeKeepsItsLegacyIdentity() {
        Map<ResourceLocation, Map<String, String>> samples = new LinkedHashMap<>();
        samples.put(EffectTypes.ATTRIBUTE, Map.of("attribute", "minecraft:generic.armor", "amount", "2"));
        samples.put(EffectTypes.DAMAGE_REDUCTION, Map.of("ratio", "0.2", "category", "bullet"));
        samples.put(EffectTypes.DAMAGE_VULNERABILITY, Map.of("ratio", "0.2", "damage_type", "minecraft:arrow"));
        samples.put(EffectTypes.DAMAGE_IMMUNITY, Map.of("damage_type_tag", "#minecraft:is_projectile"));
        samples.put(EffectTypes.RESCUE, Map.of("threshold", "0.3"));
        samples.put(EffectTypes.EFFECT_IMMUNITY, Map.of("effects", "minecraft:poison,minecraft:blindness"));
        samples.put(EffectTypes.EFFECT_DURATION, Map.of("effects", "minecraft:poison", "multiplier", "0.5"));
        samples.put(EffectTypes.STEP_SILENCE, Map.of("sneak_only", "true"));
        samples.put(EffectTypes.VISIBILITY, Map.of("multiplier", "0.75", "still_ticks", "40"));
        samples.put(EffectTypes.EXPOSURE, Map.of("ticks", "100", "on_attack", "true"));
        samples.put(EffectTypes.SCAN, Map.of("radius", "12"));
        samples.put(EffectTypes.EXHAUSTION, Map.of("general", "0.5", "sprint", "1.2"));
        assertEquals(12, samples.size(), "sample table must cover every built-in effect type");
        for (Map.Entry<ResourceLocation, Map<String, String>> entry : samples.entrySet()) {
            EffectSpec spec = new EffectSpec(entry.getKey(), "sample", entry.getValue());
            ResolvedEffect resolved = EffectTypes.resolve(spec).getOrThrow();
            assertEquals(EffectIdentity.legacy(spec), EffectIdentity.typed(spec, resolved),
                    "typed identity drifted for " + entry.getKey());
            assertEquals(EffectIdentity.typed(spec, resolved), EffectIdentity.of(spec),
                    "normal definitions must use the typed identity for " + entry.getKey());
        }
    }

    @Test
    void omittedSwitchesMatchExplicitDefaults() {
        assertSameIdentity(new EffectSpec(EffectTypes.STEP_SILENCE, "step", Map.of()),
                new EffectSpec(EffectTypes.STEP_SILENCE, "step", Map.of("sneak_only", "false")));
        assertSameIdentity(new EffectSpec(EffectTypes.EXPOSURE, "exposure", Map.of()),
                new EffectSpec(EffectTypes.EXPOSURE, "exposure",
                        Map.of("on_attack", "false", "on_hurt", "true")));
        assertSameIdentity(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2")),
                new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2",
                                "operation", "add_value")));
    }

    @Test
    void behaviorSwitchesRemainPartOfTheIdentity() {
        assertNotEquals(EffectIdentity.of(new EffectSpec(EffectTypes.STEP_SILENCE, "step", Map.of())),
                EffectIdentity.of(new EffectSpec(EffectTypes.STEP_SILENCE, "step",
                        Map.of("sneak_only", "true"))));
        assertNotEquals(EffectIdentity.of(new EffectSpec(EffectTypes.EXPOSURE, "exposure", Map.of())),
                EffectIdentity.of(new EffectSpec(EffectTypes.EXPOSURE, "exposure",
                        Map.of("on_attack", "true"))));
        assertNotEquals(EffectIdentity.of(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"))),
                EffectIdentity.of(new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2",
                                "operation", "add_multiplied_total"))));
        assertNotEquals(EffectIdentity.of(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                        Map.of("ratio", "0.2", "damage_type", "minecraft:arrow"))),
                EffectIdentity.of(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                        Map.of("ratio", "0.2", "damage_type", "minecraft:trident"))));
    }

    @Test
    void normalizationCoversTagsCategoriesAndEffectLists() {
        assertSameIdentity(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                        Map.of("ratio", "0.2", "damage_type_tag", "#minecraft:is_projectile")),
                new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                        Map.of("ratio", "0.2", "damage_type_tag", "minecraft:is_projectile")));
        assertSameIdentity(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bullet",
                        Map.of("ratio", "0.2", "category", "bullet")),
                new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bullet",
                        Map.of("ratio", "0.2", "category", "BULLET")));
        assertSameIdentity(new EffectSpec(EffectTypes.EFFECT_IMMUNITY, "immune",
                        Map.of("effects", "minecraft:poison,minecraft:blindness")),
                new EffectSpec(EffectTypes.EFFECT_IMMUNITY, "immune",
                        Map.of("effects", "minecraft:blindness,minecraft:poison,minecraft:poison")));
        assertSameIdentity(new EffectSpec(EffectTypes.EFFECT_DURATION, "duration",
                        Map.of("effects", "minecraft:poison,minecraft:blindness", "multiplier", "0.5")),
                new EffectSpec(EffectTypes.EFFECT_DURATION, "duration",
                        Map.of("effects", "minecraft:blindness,minecraft:poison", "multiplier", "0.5")));
    }

    @Test
    void balanceValuesAndParameterOrderDoNotChangeTheIdentity() {
        assertEquals(EffectIdentity.of(scan("8")), EffectIdentity.of(scan("12")));
        assertEquals(EffectIdentity.of(new EffectSpec(EffectTypes.VISIBILITY, "hidden",
                        Map.of("multiplier", "0.75", "still_ticks", "40"))),
                EffectIdentity.of(new EffectSpec(EffectTypes.VISIBILITY, "hidden",
                        Map.of("multiplier", "0.5", "still_ticks", "20"))));
        Map<String, String> firstOrder = new LinkedHashMap<>();
        firstOrder.put("ratio", "0.2");
        firstOrder.put("damage_type", "minecraft:arrow");
        Map<String, String> reversedOrder = new LinkedHashMap<>();
        reversedOrder.put("damage_type", "minecraft:arrow");
        reversedOrder.put("ratio", "0.2");
        assertSameIdentity(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard", firstOrder),
                new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard", reversedOrder));
    }

    @Test
    void invalidDefinitionsAndUnknownTypesKeepTheLegacyIdentity() {
        EffectSpec invalid = new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bad", Map.of("ratio", "1.5"));
        assertEquals(EffectIdentity.legacy(invalid), EffectIdentity.of(invalid));
        EffectSpec unknown = new EffectSpec(TestDefinitions.id("unknown_effect"), "x",
                Map.of("effects", "minecraft:poison,b,minecraft:poison"));
        assertEquals(EffectIdentity.legacy(unknown), EffectIdentity.of(unknown));
        EffectSpec invalidSwitch = new EffectSpec(EffectTypes.STEP_SILENCE, "step",
                Map.of("sneak_only", "maybe"));
        assertEquals(EffectIdentity.legacy(invalidSwitch), EffectIdentity.of(invalidSwitch));
    }

    @Test
    void historicalEncodingWinsWhenTypedNormalizationWouldDrift() {
        EffectSpec unqualified = new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                Map.of("ratio", "0.2", "damage_type", "arrow"));
        ResolvedEffect resolved = EffectTypes.resolve(unqualified).getOrThrow();

        assertNotEquals(EffectIdentity.legacy(unqualified),
                EffectIdentity.typed(unqualified, resolved));
        assertEquals(EffectIdentity.legacy(unqualified), EffectIdentity.of(unqualified));
        assertTrue(EffectIdentity.needsLegacyCompatibility(unqualified));

        EffectSpec extraLegacyParam = new EffectSpec(EffectTypes.VISIBILITY, "hidden",
                Map.of("multiplier", "0.5", "effects", "minecraft:poison"));
        assertNotEquals(EffectIdentity.legacy(extraLegacyParam),
                EffectIdentity.typed(extraLegacyParam,
                        EffectTypes.resolve(extraLegacyParam).getOrThrow()));
        assertEquals(EffectIdentity.legacy(extraLegacyParam), EffectIdentity.of(extraLegacyParam));
    }

    private static EffectSpec scan(String radius) {
        return new EffectSpec(EffectTypes.SCAN, "scan", Map.of("radius", radius));
    }

    private static void assertSameIdentity(EffectSpec first, EffectSpec second) {
        assertEquals(EffectIdentity.of(first), EffectIdentity.of(second));
        assertEquals(EffectTypes.resolve(first).getOrThrow(), EffectTypes.resolve(second).getOrThrow());
    }
}
