package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginFilter;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidation;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidator;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginValidatorTest {
    private static final ResourceLocation PLUGIN_ITEM = TestDefinitions.id("test_plugin");
    private static final Holder<SoundEvent> SOUND =
            Holder.direct(SoundEvent.createVariableRangeEvent(TestDefinitions.id("test", "sound")));

    @Test
    void compatiblePluginIsAccepted() {
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, new TestDefinitions());
        assertTrue(validation.ok(), validation.display());
    }

    @Test
    void noArmorDefinitionIsRejected() {
        PluginValidation validation = PluginValidator.validate(null, "main",
                rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.NO_ARMOR_DEFINITION, validation.status());
    }

    @Test
    void missingArmorSlotIsRejected() {
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("aux")),
                "main", rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.SLOT_NOT_AVAILABLE, validation.status());
    }

    @Test
    void missingPluginDefinitionIsRejected() {
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", null, PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.NO_PLUGIN_DEFINITION, validation.status());
    }

    @Test
    void incompatiblePartIsRejected() {
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", rescuePlugin(List.of(ArmorItem.Type.HELMET)), PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.PLUGIN_INCOMPATIBLE, validation.status());
    }

    @Test
    void whitelistAbsentAcceptsEveryCompatiblePlugin() {
        TestDefinitions definitions = new TestDefinitions();
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, definitions);
        assertTrue(validation.ok());
    }

    @Test
    void explicitEmptyWhitelistRejectsEveryPlugin() {
        PluginValidation validation = PluginValidator.validate(armor(Optional.of(List.of()), List.of("main")),
                "main", rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.NOT_ALLOWED_BY_ARMOR, validation.status());
    }

    @Test
    void itemWhitelistAcceptsOnlyTheNamedItem() {
        ArmorDefinition armor = armor(Optional.of(List.of(PluginFilter.item(PLUGIN_ITEM))), List.of("main"));
        assertTrue(PluginValidator.validate(armor, "main",
                rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, new TestDefinitions()).ok());
        assertFalse(PluginValidator.validate(armor, "main",
                rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), TestDefinitions.id("other_plugin"),
                new TestDefinitions()).ok());
    }

    @Test
    void tagWhitelistUsesTheCurrentTagLookup() {
        TestDefinitions definitions = new TestDefinitions().tag("medical_plugins", "test_plugin");
        ArmorDefinition armor = armor(Optional.of(List.of(
                PluginFilter.tag(TestDefinitions.id("medical_plugins")))), List.of("main"));
        assertTrue(PluginValidator.validate(armor, "main",
                rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), PLUGIN_ITEM, definitions).ok());
        assertFalse(PluginValidator.validate(armor, "main",
                rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE)), TestDefinitions.id("other_plugin"),
                definitions).ok());
    }

    @Test
    void reloadedTagDataCanRevokeACompatibilityDecision() {
        ArmorDefinition armor = armor(Optional.of(List.of(
                PluginFilter.tag(TestDefinitions.id("medical_plugins")))), List.of("main"));
        PluginDefinition plugin = rescuePlugin(List.of(ArmorItem.Type.CHESTPLATE));
        assertTrue(PluginValidator.validate(armor, "main", plugin, PLUGIN_ITEM,
                new TestDefinitions().tag("medical_plugins", "test_plugin")).ok());
        assertEquals(PluginValidation.Status.NOT_ALLOWED_BY_ARMOR,
                PluginValidator.validate(armor, "main", plugin, PLUGIN_ITEM,
                        new TestDefinitions()).status());
    }

    @Test
    void unsupportedBehaviorIsRejected() {
        PluginDefinition plugin = new PluginDefinition(
                TestDefinitions.id("unknown_effect"), Map.of(), List.of("main"), List.of(),
                List.of(ArmorItem.Type.CHESTPLATE));
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", plugin, PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.UNSUPPORTED_EFFECT, validation.status());
    }

    @Test
    void invalidParametersAreRejectedWithoutLosingTheItem() {
        PluginDefinition plugin = new PluginDefinition(EffectTypes.RESCUE,
                Map.of("threshold", "2"), List.of("main"), List.of(),
                List.of(ArmorItem.Type.CHESTPLATE));
        PluginValidation validation = PluginValidator.validate(armor(Optional.empty(), List.of("main")),
                "main", plugin, PLUGIN_ITEM, new TestDefinitions());
        assertEquals(PluginValidation.Status.INVALID_EFFECT_PARAMS, validation.status());
        assertTrue(validation.display().contains("threshold"));
    }

    private static ArmorDefinition armor(Optional<List<PluginFilter>> whitelist, List<String> slots) {
        return new ArmorDefinition("medical", ArmorItem.Type.CHESTPLATE, 0, 0, 0, 0, 1, SOUND,
                Ingredient.EMPTY, slots, List.of(), whitelist);
    }

    private static PluginDefinition rescuePlugin(List<ArmorItem.Type> parts) {
        return new PluginDefinition(EffectTypes.RESCUE, Map.of("threshold", "0.3", "cooldown_ticks", "600"),
                List.of("main"), List.of(), parts);
    }
}
