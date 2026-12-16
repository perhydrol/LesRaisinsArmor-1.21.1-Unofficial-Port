package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.CatalogItem;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.PluginCompatibilityRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.SuitRuleRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.ViewerText;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentCatalogTest {
    private static final List<ArmorItem.Type> ALL = List.of(ArmorItem.Type.HELMET,
            ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);

    @Test
    void pluginCompatibilityUsesTheLiveValidatorAndKeepsStableIds() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of())
                .armor("a_chest", "a", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of())
                .plugin("scan_plugin", EffectTypes.SCAN, scanParams(), List.of(ArmorItem.Type.HELMET))
                .plugin("chest_plugin", EffectTypes.SCAN, scanParams(),
                        List.of(ArmorItem.Type.CHESTPLATE));
        EquipmentCatalog catalog = catalog(definitions, List.of(
                item(definitions, "a_helmet", null),
                item(definitions, "a_chest", null),
                item(definitions, "scan_plugin", "scan_plugin"),
                item(definitions, "chest_plugin", "chest_plugin")));
        List<PluginCompatibilityRecord> records = catalog.pluginCompatibility();
        assertEquals(2, records.size());
        assertEquals(records.size(), records.stream().map(PluginCompatibilityRecord::id).distinct().count());
        assertTrue(records.stream().allMatch(record -> record.id().getPath().startsWith("/")));
        assertTrue(records.stream().anyMatch(record -> record.armorItem().equals(TestDefinitions.id("a_helmet"))
                && record.pluginItem().equals(TestDefinitions.id("scan_plugin"))));
        assertTrue(records.stream().anyMatch(record -> record.armorItem().equals(TestDefinitions.id("a_chest"))
                && record.pluginItem().equals(TestDefinitions.id("chest_plugin"))));
        assertTrue(records.stream().noneMatch(record -> record.armorItem().equals(TestDefinitions.id("a_helmet"))
                && record.pluginItem().equals(TestDefinitions.id("chest_plugin"))));
    }

    @Test
    void suitPageOnlyContainsRealCandidates() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("joker_armed_helmet", "joker_armed", ArmorItem.Type.HELMET, List.of("main"), List.of())
                .armor("joker_armed_chestplate", "joker_armed", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of())
                .suit("joker_armed_pair", new SuitDefinition(
                        List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE),
                        ArmorItem.Type.CHESTPLATE, List.of(scanEffect()),
                        Map.of(ArmorItem.Type.HELMET, List.of(TestDefinitions.id("joker_armed")),
                                ArmorItem.Type.CHESTPLATE, List.of(TestDefinitions.id("joker_armed"))),
                        10, "joker"));
        EquipmentCatalog catalog = catalog(definitions, List.of(
                item(definitions, "joker_armed_helmet", null),
                item(definitions, "joker_armed_chestplate", null)));
        List<SuitRuleRecord> pages = catalog.suitRules();
        assertEquals(1, pages.size());
        SuitRuleRecord page = pages.get(0);
        assertEquals(2, page.queryItems().size());
        assertTrue(page.candidates(ArmorItem.Type.HELMET).contains(TestDefinitions.id("joker_armed_helmet")));
        assertTrue(page.candidates(ArmorItem.Type.CHESTPLATE).contains(TestDefinitions.id("joker_armed_chestplate")));
        assertTrue(page.candidates(ArmorItem.Type.LEGGINGS).isEmpty());
        assertTrue(page.candidates(ArmorItem.Type.BOOTS).isEmpty());
    }

    @Test
    void suitLookupIncludesEveryAlternativeWithoutRequiringAnEquippedSet() {
        var helmet = TestDefinitions.id("a_helmet");
        var alternate = TestDefinitions.id("b_helmet");
        var chest = TestDefinitions.id("a_chest");
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of(), List.of())
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of(), List.of())
                .armor("a_chest", "a", ArmorItem.Type.CHESTPLATE, List.of(), List.of())
                .armor("b_chest", "b", ArmorItem.Type.CHESTPLATE, List.of(), List.of())
                .suit("a", new SuitDefinition(
                        List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE),
                        ArmorItem.Type.CHESTPLATE, List.of(scanEffect()),
                        Map.of(ArmorItem.Type.HELMET, List.of(TestDefinitions.id("a"), TestDefinitions.id("b"))),
                        0, ""));
        EquipmentCatalog catalog = catalog(definitions, List.of(
                item(definitions, "a_helmet", null), item(definitions, "b_helmet", null),
                item(definitions, "a_chest", null), item(definitions, "b_chest", null)));

        SuitRuleRecord page = catalog.suitRules().getFirst();
        assertEquals(Set.of(helmet, alternate, chest), Set.copyOf(page.queryItems()));
        assertEquals(List.of(List.of(helmet, alternate), List.of(chest)), ViewerText.inputGroups(page));
    }

    @Test
    void highPriorityRuleIsMarkedAsWinnerAndReplacement() {
        TestDefinitions definitions = mixedDefinitions();
        EquipmentCatalog catalog = catalog(definitions, fourAppearanceItems(definitions, "a"));
        List<SuitRuleRecord> pages = catalog.suitRules();
        assertEquals(2, pages.size());
        SuitRuleRecord high = pages.stream().filter(page -> page.ruleId().equals(TestDefinitions.id("high")))
                .findFirst().orElseThrow();
        SuitRuleRecord low = pages.stream().filter(page -> page.ruleId().equals(TestDefinitions.id("low")))
                .findFirst().orElseThrow();
        assertTrue(high.winner());
        assertEquals(TestDefinitions.id("high"), high.winningSuit().orElseThrow());
        assertFalse(low.winner());
        assertEquals(TestDefinitions.id("high"), low.winningSuit().orElseThrow());
    }

    @Test
    void identicalInnateAbilitiesAreGroupedWithoutUsingPlayerEquipment() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of(scanEffect()))
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of("main"), List.of(scanEffect()))
                .plugin("scan_plugin", EffectTypes.SCAN, scanParams(), List.of(ArmorItem.Type.HELMET));
        EquipmentCatalog catalog = catalog(definitions, List.of(
                item(definitions, "a_helmet", null),
                item(definitions, "b_helmet", null),
                item(definitions, "scan_plugin", "scan_plugin")));
        var abilities = catalog.abilities();
        var innate = abilities.stream()
                .filter(record -> record.kind() == EquipmentCatalog.AbilityKind.INNATE)
                .toList();
        var plugins = abilities.stream()
                .filter(record -> record.kind() == EquipmentCatalog.AbilityKind.PLUGIN)
                .toList();
        assertEquals(1, innate.size());
        assertEquals(2, innate.get(0).queryItems().size());
        assertEquals(1, plugins.size());
        assertEquals(abilities.size(), abilities.stream().map(record -> record.id()).distinct().count());
        assertTrue(catalog.problems().isEmpty());
    }

    @Test
    void balanceChangesKeepTheStableAbilityId() {
        TestDefinitions first = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(scanEffect(8)));
        TestDefinitions second = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(scanEffect(12)));
        var firstAbility = catalog(first, List.of(item(first, "a_helmet", null))).abilities().get(0);
        var secondAbility = catalog(second, List.of(item(second, "a_helmet", null))).abilities().get(0);
        assertEquals(firstAbility.id(), secondAbility.id());
        assertFalse(firstAbility.varies());
    }

    @Test
    void omittedBehaviorSwitchesShareThePageWithExplicitDefaults() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.STEP_SILENCE, "step", Map.of())))
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.STEP_SILENCE, "step",
                                Map.of("sneak_only", "false"))))
                .armor("c_helmet", "c", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.EXPOSURE, "exposure", Map.of())))
                .armor("d_helmet", "d", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.EXPOSURE, "exposure",
                                Map.of("on_attack", "false", "on_hurt", "true"))))
                .armor("e_helmet", "e", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.EXPOSURE, "exposure",
                                Map.of("on_attack", "true"))));
        var abilities = catalog(definitions, List.of(
                item(definitions, "a_helmet", null),
                item(definitions, "b_helmet", null),
                item(definitions, "c_helmet", null),
                item(definitions, "d_helmet", null),
                item(definitions, "e_helmet", null))).abilities();

        assertEquals(3, abilities.size());
        var silence = abilities.stream()
                .filter(record -> record.spec().type().equals(EffectTypes.STEP_SILENCE))
                .findFirst().orElseThrow();
        assertTrue(silence.varies());
        assertEquals(2, silence.queryItems().size());
        var exposureDefault = abilities.stream()
                .filter(record -> record.spec().type().equals(EffectTypes.EXPOSURE)
                        && record.queryItems().size() == 2)
                .findFirst().orElseThrow();
        assertTrue(exposureDefault.varies());
    }

    @Test
    void invalidEffectIsReportedWithoutDroppingValidPages() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "bad",
                                Map.of("ratio", "1.5")), scanEffect()));
        EquipmentCatalog catalog = catalog(definitions,
                List.of(item(definitions, "a_helmet", null)));

        assertEquals(1, catalog.abilities().size());
        assertTrue(catalog.problems().stream()
                .anyMatch(problem -> problem.contains("damage_reduction ratio must be in [0, 1]")));
    }

    @Test
    void sameSemanticsWithDifferentValuesShareOnePageAndAreMarkedAsVaries() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(scanEffect(8)))
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(scanEffect(12)));
        var abilities = catalog(definitions, List.of(
                item(definitions, "a_helmet", null),
                item(definitions, "b_helmet", null))).abilities();
        assertEquals(1, abilities.size());
        assertTrue(abilities.get(0).varies());
        assertEquals(2, abilities.get(0).queryItems().size());
    }

    @Test
    void semanticSelectorsRemainPartOfTheAbilityIdentity() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(damageReduction("minecraft:arrow")))
                .armor("b_helmet", "b", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(damageReduction("minecraft:trident")));
        var abilities = catalog(definitions, List.of(
                item(definitions, "a_helmet", null),
                item(definitions, "b_helmet", null))).abilities();
        assertEquals(2, abilities.size());
        assertEquals(2, abilities.stream().map(record -> record.id()).distinct().count());
    }

    @Test
    void unavailableOptionalAbilityIsNotPublished() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"),
                        List.of(damageReduction("minecraft:arrow")));
        EquipmentCatalog catalog = new EquipmentCatalog(definitions,
                List.of(item(definitions, "a_helmet", null)), net.minecraft.core.RegistryAccess.EMPTY);
        assertTrue(catalog.abilities().isEmpty());
        assertTrue(catalog.problems().stream().anyMatch(problem -> problem.contains("unavailable")));
    }

    @Test
    void duplicateStableIdsAreReportedInsteadOfSilentlyColliding() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of())
                .plugin("scan_plugin", EffectTypes.SCAN, scanParams(), List.of(ArmorItem.Type.HELMET));
        CatalogItem duplicate = item(definitions, "a_helmet", null);
        EquipmentCatalog catalog = catalog(definitions, List.of(duplicate, duplicate,
                item(definitions, "scan_plugin", "scan_plugin")));
        catalog.pluginCompatibility();
        assertTrue(catalog.problems().stream().anyMatch(problem -> problem.contains("Duplicate viewer id")));
    }

    private static TestDefinitions mixedDefinitions() {
        return new TestDefinitions()
                .armor("a_helmet", "a", ArmorItem.Type.HELMET, List.of("main"), List.of())
                .armor("a_chest", "a", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of())
                .armor("a_legs", "a", ArmorItem.Type.LEGGINGS, List.of("main"), List.of())
                .armor("a_boots", "a", ArmorItem.Type.BOOTS, List.of("main"), List.of())
                .suit("low", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(scanEffect()),
                        Map.of(ArmorItem.Type.HELMET, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.CHESTPLATE, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.LEGGINGS, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.BOOTS, List.of(TestDefinitions.id("a"))),
                        10, "group"))
                .suit("high", new SuitDefinition(ALL, ArmorItem.Type.CHESTPLATE, List.of(scanEffect()),
                        Map.of(ArmorItem.Type.HELMET, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.CHESTPLATE, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.LEGGINGS, List.of(TestDefinitions.id("a")),
                                ArmorItem.Type.BOOTS, List.of(TestDefinitions.id("a"))),
                        20, "group"));
    }

    private static List<CatalogItem> fourAppearanceItems(TestDefinitions definitions, String prefix) {
        return List.of(
                item(definitions, prefix + "_helmet", null),
                item(definitions, prefix + "_chest", null),
                item(definitions, prefix + "_legs", null),
                item(definitions, prefix + "_boots", null));
    }

    private static EquipmentCatalog catalog(TestDefinitions definitions, List<CatalogItem> items) {
        return new EquipmentCatalog(definitions, items);
    }

    private static CatalogItem item(TestDefinitions definitions, String path, String pluginPath) {
        ResourceLocation id = TestDefinitions.id(path);
        return new CatalogItem(id, definitions.armor(id),
                pluginPath == null ? null : definitions.plugin(TestDefinitions.id(pluginPath)));
    }

    private static EffectSpec scanEffect() {
        return scanEffect(8);
    }

    private static EffectSpec scanEffect(int radius) {
        Map<String, String> params = new java.util.HashMap<>(scanParams());
        params.put("radius", Integer.toString(radius));
        return new EffectSpec(EffectTypes.SCAN, "scan", params);
    }

    private static EffectSpec damageReduction(String damageType) {
        return new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "guard",
                Map.of("ratio", "0.25", "damage_type", damageType));
    }

    private static Map<String, String> scanParams() {
        return Map.of("radius", "8", "duration_ticks", "100",
                "cooldown_ticks", "600", "durability_cost", "2");
    }
}
