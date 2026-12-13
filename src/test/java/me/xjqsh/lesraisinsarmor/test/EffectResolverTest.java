package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EffectResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.RawArmor;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectResolverTest {
    private static final EffectSpec INNATE = attribute("innate_armor", "1");
    private static final EffectSpec SUIT_A = attribute("suit_armor_a", "2");
    private static final EffectSpec SUIT_B = attribute("suit_armor_b", "3");

    @Test
    void innateSuitAndPluginsRemainDistinctSources() {
        EffectResolver.Resolution resolution = resolve(fullSnapshot(true));
        assertEquals(5, resolution.contributions().size());
        assertEquals(5, resolution.contributions().stream()
                .filter(contribution -> contribution.effect().kind() == ResolvedEffect.Kind.ATTRIBUTE).count());
        assertTrue(resolution.problems().isEmpty());
        List<String> keys = resolution.contributions().stream().map(EffectContribution::key).toList();
        assertEquals(keys.stream().distinct().count(), keys.size());
    }

    @Test
    void removingOnePluginLeavesTheOtherSources() {
        EffectResolver.Resolution resolution = resolve(fullSnapshot(false));
        assertEquals(4, resolution.contributions().size());
        assertTrue(resolution.contributions().stream()
                .anyMatch(contribution -> contribution.source() instanceof EffectSource.Suit));
        assertTrue(resolution.contributions().stream()
                .anyMatch(contribution -> contribution.source() instanceof EffectSource.Innate));
        assertEquals(1, resolution.contributions().stream()
                .filter(contribution -> contribution.source() instanceof EffectSource.Plugin).count());
    }

    @Test
    void incompleteSuitDoesNotContribute() {
        EffectResolver.Resolution resolution = resolve(partialSnapshot());
        assertFalse(resolution.contributions().stream()
                .anyMatch(contribution -> contribution.source() instanceof EffectSource.Suit));
    }

    @Test
    void configurationFlagsRemoveOnlyTheirOwnSourceClass() {
        EffectResolver.Resolution noAttribute = EffectResolver.resolve(fullSnapshot(true),
                new EffectResolver.Options(false, true));
        assertTrue(noAttribute.contributions().stream()
                .noneMatch(contribution -> contribution.effect().kind() == ResolvedEffect.Kind.ATTRIBUTE));

        EffectResolver.Resolution noSuit = EffectResolver.resolve(fullSnapshot(true),
                new EffectResolver.Options(true, false));
        assertTrue(noSuit.contributions().stream()
                .noneMatch(contribution -> contribution.source() instanceof EffectSource.Suit));
        assertEquals(3, noSuit.contributions().size());
    }

    @Test
    void invalidEffectIsReportedAndOtherContributionsSurvive() {
        TestDefinitions definitions = definitions(true)
                .armor("medical_helmet", "medical", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.ATTRIBUTE, "broken", Map.of("amount", "1"))));
        EquipmentSnapshot broken = EquipmentResolver.resolve(rawFull(true), definitions);
        EffectResolver.Resolution resolution = EffectResolver.resolve(broken,
                new EffectResolver.Options(true, true));
        assertTrue(resolution.problems().stream()
                .anyMatch(problem -> problem.contains("Missing required parameter attribute")));
        assertEquals(5, resolution.contributions().size());
    }

    @Test
    void effectOrderInsideDefinitionDoesNotChangeContributionOrder() {
        EquipmentSnapshot first = EquipmentResolver.resolve(rawFull(true), definitions(true));
        EquipmentSnapshot reversed = EquipmentResolver.resolve(rawFull(true), definitions(false));
        List<String> keysFirst = resolve(first).contributions().stream()
                .map(EffectContribution::key).toList();
        List<String> keysReversed = resolve(reversed).contributions().stream()
                .map(EffectContribution::key).toList();
        assertEquals(keysFirst, keysReversed);
    }

    @Test
    void duplicateSourceIsDeduplicatedWithAProblem() {
        EquipmentSnapshot base = EquipmentResolver.resolve(rawFull(true), definitions(true));
        EquipmentSnapshot.ArmorPiece piece = base.piece(ArmorItem.Type.CHESTPLATE).orElseThrow();
        EquipmentSnapshot duplicated = new EquipmentSnapshot(
                List.of(piece, piece), base.suits(), List.of());
        EffectResolver.Resolution resolution = resolve(duplicated);
        assertEquals(5, resolution.contributions().size());
        assertTrue(resolution.problems().stream()
                .anyMatch(problem -> problem.contains("Duplicate effect source")));
    }

    private static EffectResolver.Resolution resolve(EquipmentSnapshot snapshot) {
        return EffectResolver.resolve(snapshot, new EffectResolver.Options(true, true));
    }

    private static EquipmentSnapshot fullSnapshot(boolean twoPlugins) {
        return EquipmentResolver.resolve(rawFull(twoPlugins), definitions(true));
    }

    private static EquipmentSnapshot partialSnapshot() {
        return EquipmentResolver.resolve(List.of(raw("medical_helmet", ArmorItem.Type.HELMET)),
                definitions(true));
    }

    private static TestDefinitions definitions(boolean normalOrder) {
        List<EffectSpec> suitEffects = normalOrder ? List.of(SUIT_A, SUIT_B) : List.of(SUIT_B, SUIT_A);
        return new TestDefinitions()
                .armor("medical_helmet", "medical", ArmorItem.Type.HELMET, List.of("main"), List.of())
                .armor("medical_chestplate", "medical", ArmorItem.Type.CHESTPLATE, List.of("main", "aux"),
                        List.of(INNATE))
                .armor("medical_leggings", "medical", ArmorItem.Type.LEGGINGS, List.of("main"), List.of())
                .armor("medical_boots", "medical", ArmorItem.Type.BOOTS, List.of("main"), List.of())
                .suit("medical", SuitDefinition.simple(List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                        ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS), ArmorItem.Type.CHESTPLATE, suitEffects))
                .plugin("test_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "3"),
                        List.of("main", "aux"), List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS));
    }

    private static List<RawArmor> rawFull(boolean twoPlugins) {
        List<RawArmor.RawPlugin> plugins = twoPlugins
                ? List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin")),
                        new RawArmor.RawPlugin("aux", TestDefinitions.id("test_plugin")))
                : List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin")));
        return List.of(
                raw("medical_helmet", ArmorItem.Type.HELMET),
                new RawArmor(ArmorItem.Type.CHESTPLATE, TestDefinitions.id("medical_chestplate"), plugins),
                raw("medical_leggings", ArmorItem.Type.LEGGINGS),
                raw("medical_boots", ArmorItem.Type.BOOTS));
    }

    private static RawArmor raw(String item, ArmorItem.Type slot) {
        return new RawArmor(slot, TestDefinitions.id(item), List.of());
    }

    private static EffectSpec attribute(String key, String amount) {
        return new EffectSpec(EffectTypes.ATTRIBUTE, key,
                Map.of("attribute", "minecraft:generic.armor", "amount", amount));
    }
}
