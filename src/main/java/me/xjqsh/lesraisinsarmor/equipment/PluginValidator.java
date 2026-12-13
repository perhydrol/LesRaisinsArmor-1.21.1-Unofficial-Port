package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginFilter;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.resources.ResourceLocation;

/**
 * Single compatibility gate shared by installation, diagnostics and effect resolution. The armor
 * and plugin rule sets are intersected here instead of being reimplemented by each caller.
 */
public final class PluginValidator {
    private PluginValidator() {
    }

    public static PluginValidation validate(ArmorDefinition armor, String slot, PluginDefinition plugin,
            ResourceLocation pluginItem, EquipmentDefinitions definitions) {
        if (armor == null) {
            return PluginValidation.fail(PluginValidation.Status.NO_ARMOR_DEFINITION,
                    "Armor definition is not loaded");
        }
        if (!armor.pluginSlots().contains(slot)) {
            return PluginValidation.fail(PluginValidation.Status.SLOT_NOT_AVAILABLE,
                    "Armor has no plugin slot " + slot);
        }
        if (plugin == null) {
            return PluginValidation.fail(PluginValidation.Status.NO_PLUGIN_DEFINITION,
                    "The item is not a plugin");
        }
        if (!plugin.appliesTo(armor, slot)) {
            return PluginValidation.fail(PluginValidation.Status.PLUGIN_INCOMPATIBLE,
                    "Plugin is not compatible with this armor part");
        }
        PluginFilter.TagLookup tags = definitions::isItemInTag;
        if (!armor.allowsPlugin(pluginItem, tags)) {
            return PluginValidation.fail(PluginValidation.Status.NOT_ALLOWED_BY_ARMOR,
                    "Armor plugin whitelist rejects this plugin");
        }
        if (!EffectTypes.supports(plugin.behavior())) {
            return PluginValidation.fail(PluginValidation.Status.UNSUPPORTED_EFFECT,
                    "Unsupported plugin effect " + plugin.behavior());
        }
        var result = EffectTypes.resolve(plugin.effect());
        if (result.error().isPresent()) {
            return PluginValidation.fail(PluginValidation.Status.INVALID_EFFECT_PARAMS,
                    result.error().get().message() + " (" + plugin.behavior() + ")");
        }
        return PluginValidation.valid();
    }
}
