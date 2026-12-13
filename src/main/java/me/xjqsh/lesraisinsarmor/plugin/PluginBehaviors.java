package me.xjqsh.lesraisinsarmor.plugin;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.item.ArmorModifierIds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Code-side plugin behavior registry. Datapacks reference a behavior ID and supply its
 * parameters; unsupported IDs are ignored with one warning per session.
 */
public final class PluginBehaviors {
    public static final ResourceLocation ATTRIBUTE = ResourceLocation.fromNamespaceAndPath(
            LesRaisinsArmor.MOD_ID, "attribute");

    private static final Set<ResourceLocation> WARNED = new HashSet<>();

    private PluginBehaviors() {
    }

    public static boolean supports(ResourceLocation behavior) {
        return ATTRIBUTE.equals(behavior);
    }

    public static List<AttributeContribution> attributeModifiers(InstalledPlugin installed,
            PluginDefinition plugin,
            ArmorDefinition armor,
            Item armorItem) {
        if (!ATTRIBUTE.equals(plugin.behavior())) {
            warnUnknown(plugin.behavior());
            return List.of();
        }
        ResourceLocation attributeId = ResourceLocation.tryParse(plugin.params().getOrDefault("attribute", ""));
        if (attributeId == null) {
            warnInvalid(plugin, "missing or invalid attribute parameter");
            return List.of();
        }
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId).orElse(null);
        if (attribute == null) {
            warnInvalid(plugin, "unknown attribute " + attributeId);
            return List.of();
        }
        double amount;
        try {
            amount = Double.parseDouble(plugin.params().getOrDefault("amount", "0"));
        } catch (NumberFormatException exception) {
            warnInvalid(plugin, "invalid amount parameter");
            return List.of();
        }
        if (!Double.isFinite(amount) || Math.abs(amount) > 10_000.0D) {
            warnInvalid(plugin, "amount is not a finite bounded value");
            return List.of();
        }
        AttributeModifier.Operation operation;
        try {
            operation = AttributeModifier.Operation.CODEC
                    .parse(com.mojang.serialization.JsonOps.INSTANCE,
                            new com.google.gson.JsonPrimitive(
                                    plugin.params().getOrDefault("operation", "add_value")))
                    .getOrThrow();
        } catch (RuntimeException exception) {
            warnInvalid(plugin, "invalid operation parameter");
            return List.of();
        }
        ResourceLocation modifierId = ArmorModifierIds.plugin(armorItem, installed.slot(), attribute);
        return List.of(new AttributeContribution(attribute,
                new AttributeModifier(modifierId, amount, operation)));
    }

    public record AttributeContribution(Holder<Attribute> attribute, AttributeModifier modifier) {
    }

    private static void warnUnknown(ResourceLocation behavior) {
        if (WARNED.add(behavior)) {
            LesRaisinsArmor.LOGGER.warn("Ignoring plugin with unsupported behavior {}", behavior);
        }
    }

    private static void warnInvalid(PluginDefinition plugin, String reason) {
        ResourceLocation behavior = plugin.behavior();
        if (WARNED.add(ResourceLocation.fromNamespaceAndPath(behavior.getNamespace(),
                behavior.getPath() + "/invalid"))) {
            LesRaisinsArmor.LOGGER.warn("Ignoring plugin behavior {}: {}", behavior, reason);
        }
    }
}
