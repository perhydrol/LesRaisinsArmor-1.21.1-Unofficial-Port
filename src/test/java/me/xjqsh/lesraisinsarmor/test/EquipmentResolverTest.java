package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.PluginFilter;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentResolverTest {
    private static final EffectSpec EMPTY_EFFECT = new EffectSpec(EffectTypes.ATTRIBUTE, "armor",
            Map.of("attribute", "minecraft:generic.armor", "amount", "1"));

    @Test
    void emptyEquipmentProducesEmptySnapshot() {
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(), new TestDefinitions());
        assertTrue(snapshot.pieces().isEmpty());
        assertTrue(snapshot.suits().isEmpty());
        assertTrue(snapshot.problems().isEmpty());
    }

    @Test
    void singlePieceReportsPartialSuit() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("medical_helmet", "medical", ArmorItem.Type.HELMET, List.of("main"), List.of(EMPTY_EFFECT));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("medical_helmet", ArmorItem.Type.HELMET)), definitions);
        assertEquals(1, snapshot.pieces().size());
        assertEquals(1, snapshot.suitPartCount(TestDefinitions.id("medical")));
        assertFalse(snapshot.suit(TestDefinitions.id("medical")).map(EquipmentSnapshot.SuitStatus::complete).orElse(false));
    }

    @Test
    void completeFourPieceSuitIsComplete() {
        TestDefinitions definitions = fullSuit();
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(fullRaw(), definitions);
        assertEquals(4, snapshot.pieces().size());
        assertEquals(4, snapshot.suitPartCount(TestDefinitions.id("medical")));
        assertTrue(snapshot.suit(TestDefinitions.id("medical")).map(EquipmentSnapshot.SuitStatus::complete).orElse(false));
    }

    @Test
    void mixedSuitsKeepIndependentCounts() {
        TestDefinitions definitions = fullSuit()
                .armor("defender_chestplate", "defender", ArmorItem.Type.CHESTPLATE, List.of("main"),
                        List.of(EMPTY_EFFECT));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("medical_helmet", ArmorItem.Type.HELMET),
                raw("defender_chestplate", ArmorItem.Type.CHESTPLATE),
                raw("medical_leggings", ArmorItem.Type.LEGGINGS),
                raw("medical_boots", ArmorItem.Type.BOOTS)), definitions);
        assertEquals(3, snapshot.suitPartCount(TestDefinitions.id("medical")));
        assertEquals(1, snapshot.suitPartCount(TestDefinitions.id("defender")));
        assertFalse(snapshot.suit(TestDefinitions.id("medical")).map(EquipmentSnapshot.SuitStatus::complete).orElse(false));
        assertFalse(snapshot.suit(TestDefinitions.id("defender")).map(EquipmentSnapshot.SuitStatus::complete).orElse(false));
    }

    @Test
    void missingDefinitionIsReportedAndSkipped() {
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("missing_helmet", ArmorItem.Type.HELMET)), new TestDefinitions());
        assertTrue(snapshot.pieces().isEmpty());
        assertEquals(1, snapshot.problems().size());
    }

    @Test
    void definitionSlotMismatchIsReportedAndSkipped() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("wrong_slot", "medical", ArmorItem.Type.CHESTPLATE, List.of("main"), List.of(EMPTY_EFFECT));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                raw("wrong_slot", ArmorItem.Type.HELMET)), definitions);
        assertTrue(snapshot.pieces().isEmpty());
        assertTrue(snapshot.problems().get(0).contains("declares slot chestplate"));
    }

    @Test
    void compatiblePluginIsActiveAndIncompatiblePartIsInactive() {
        TestDefinitions definitions = fullSuit()
                .plugin("test_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"),
                        List.of(ArmorItem.Type.CHESTPLATE));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                new RawArmor(ArmorItem.Type.CHESTPLATE, TestDefinitions.id("medical_chestplate"),
                        List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin")))),
                new RawArmor(ArmorItem.Type.HELMET, TestDefinitions.id("medical_helmet"),
                        List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin"))))),
                definitions);
        assertTrue(snapshot.piece(ArmorItem.Type.CHESTPLATE).orElseThrow().plugins().get(0).active());
        assertFalse(snapshot.piece(ArmorItem.Type.HELMET).orElseThrow().plugins().get(0).active());
        assertTrue(snapshot.problems().stream().anyMatch(problem -> problem.contains("inactive")));
    }

    @Test
    void armorWhitelistControlsActivation() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("medical_chestplate", "medical", ArmorItem.Type.CHESTPLATE, List.of("main"),
                        Optional.of(List.of(PluginFilter.item(TestDefinitions.id("allowed_plugin")))),
                        List.of(EMPTY_EFFECT))
                .plugin("allowed_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"),
                        List.of(ArmorItem.Type.CHESTPLATE))
                .plugin("other_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "3"),
                        List.of(ArmorItem.Type.CHESTPLATE));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                new RawArmor(ArmorItem.Type.CHESTPLATE, TestDefinitions.id("medical_chestplate"),
                        List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("allowed_plugin")),
                                new RawArmor.RawPlugin("aux", TestDefinitions.id("other_plugin"))))),
                definitions);
        List<EquipmentSnapshot.PluginView> plugins = snapshot.piece(ArmorItem.Type.CHESTPLATE)
                .orElseThrow().plugins();
        assertTrue(plugins.get(0).active());
        assertFalse(plugins.get(1).active());
    }

    @Test
    void explicitEmptyWhitelistDeniesEverything() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("medical_chestplate", "medical", ArmorItem.Type.CHESTPLATE, List.of("main"),
                        Optional.of(List.of()), List.of(EMPTY_EFFECT))
                .plugin("test_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"),
                        List.of(ArmorItem.Type.CHESTPLATE));
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                new RawArmor(ArmorItem.Type.CHESTPLATE, TestDefinitions.id("medical_chestplate"),
                        List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin"))))),
                definitions);
        assertFalse(snapshot.piece(ArmorItem.Type.CHESTPLATE).orElseThrow().plugins().get(0).active());
    }

    @Test
    void tagWhitelistAcceptsMatchingPlugin() {
        TestDefinitions definitions = new TestDefinitions()
                .armor("medical_chestplate", "medical", ArmorItem.Type.CHESTPLATE, List.of("main"),
                        Optional.of(List.of(PluginFilter.tag(TestDefinitions.id("medical_plugins")))),
                        List.of(EMPTY_EFFECT))
                .plugin("test_plugin", EffectTypes.ATTRIBUTE,
                        Map.of("attribute", "minecraft:generic.armor", "amount", "2"),
                        List.of(ArmorItem.Type.CHESTPLATE))
                .tag("medical_plugins", "test_plugin");
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(List.of(
                new RawArmor(ArmorItem.Type.CHESTPLATE, TestDefinitions.id("medical_chestplate"),
                        List.of(new RawArmor.RawPlugin("main", TestDefinitions.id("test_plugin"))))),
                definitions);
        assertTrue(snapshot.piece(ArmorItem.Type.CHESTPLATE).orElseThrow().plugins().get(0).active());
    }

    private static TestDefinitions fullSuit() {
        return new TestDefinitions()
                .armor("medical_helmet", "medical", ArmorItem.Type.HELMET, List.of("main"), List.of(EMPTY_EFFECT))
                .armor("medical_chestplate", "medical", ArmorItem.Type.CHESTPLATE, List.of("main"),
                        List.of(EMPTY_EFFECT))
                .armor("medical_leggings", "medical", ArmorItem.Type.LEGGINGS, List.of("main"),
                        List.of(EMPTY_EFFECT))
                .armor("medical_boots", "medical", ArmorItem.Type.BOOTS, List.of("main"), List.of(EMPTY_EFFECT))
                .suit("medical", SuitDefinition.simple(
                        List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS),
                        ArmorItem.Type.CHESTPLATE,
                        List.of(new EffectSpec(EffectTypes.ATTRIBUTE, "suit_armor",
                                Map.of("attribute", "minecraft:generic.armor", "amount", "1")))));
    }

    private static List<RawArmor> fullRaw() {
        return List.of(
                raw("medical_helmet", ArmorItem.Type.HELMET),
                raw("medical_chestplate", ArmorItem.Type.CHESTPLATE),
                raw("medical_leggings", ArmorItem.Type.LEGGINGS),
                raw("medical_boots", ArmorItem.Type.BOOTS));
    }

    private static RawArmor raw(String item, ArmorItem.Type slot) {
        ResourceLocation id = TestDefinitions.id(item);
        return new RawArmor(slot, id, List.of());
    }
}
