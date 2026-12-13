package me.xjqsh.lesraisinsarmor.item;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;

/**
 * Stable modifier IDs with a single attribute namespace included in the path. Every dynamic effect
 * contribution also carries its source location, so two copies of the same effect never share an
 * ID and removing one source cannot remove another source's modifier.
 */
public final class ArmorModifierIds {
    private ArmorModifierIds() {
    }

    public static ResourceLocation base(Item item, Holder<Attribute> attribute) {
        return id(item, "base/" + attributeKey(attribute));
    }

    public static ResourceLocation effect(EffectSource source, ResourceLocation attribute) {
        return switch (source) {
            case EffectSource.Innate innate -> id(innate.armorItem(),
                    "innate/" + innate.effectKey() + "/" + attributeKey(attribute));
            case EffectSource.Suit suit -> ResourceLocation.fromNamespaceAndPath(
                    suit.suit().getNamespace(),
                    "suit/" + suit.suit().getPath() + "/" + suit.effectKey() + "/" + attributeKey(attribute));
            case EffectSource.Plugin plugin -> id(plugin.armorItem(),
                    "plugin/" + plugin.pluginSlot() + "/" + plugin.effectKey() + "/"
                            + attributeKey(attribute));
        };
    }

    private static ResourceLocation id(Item item, String suffix) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return id(itemId == null ? ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "unknown") : itemId,
                suffix);
    }

    private static ResourceLocation id(ResourceLocation itemId, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(itemId.getNamespace(), itemId.getPath() + "/" + suffix);
    }

    private static String attributeKey(Holder<Attribute> attribute) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        return id == null ? "unknown" : attributeKey(id);
    }

    private static String attributeKey(ResourceLocation attribute) {
        return attribute.getNamespace() + "/" + attribute.getPath();
    }
}
