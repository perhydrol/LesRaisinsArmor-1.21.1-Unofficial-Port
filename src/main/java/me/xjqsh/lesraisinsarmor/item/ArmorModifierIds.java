package me.xjqsh.lesraisinsarmor.item;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;

/**
 * Stable modifier IDs derived from the item and attribute IDs. Recomputing a modifier with the
 * same ID replaces the previous contribution instead of stacking a second copy.
 */
public final class ArmorModifierIds {
    private ArmorModifierIds() {
    }

    public static ResourceLocation base(Item item, Holder<Attribute> attribute) {
        return id(item, "armor/" + attributePath(attribute));
    }

    public static ResourceLocation plugin(Item item, String slot, Holder<Attribute> attribute) {
        return id(item, "plugin/" + slot + "/" + attributePath(attribute));
    }

    private static ResourceLocation id(Item item, String suffix) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        String namespace = itemId == null ? LesRaisinsArmor.MOD_ID : itemId.getNamespace();
        String path = itemId == null ? "unknown" : itemId.getPath();
        return ResourceLocation.fromNamespaceAndPath(namespace, path + "/" + suffix);
    }

    private static String attributePath(Holder<Attribute> attribute) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        return id == null ? "unknown" : id.getPath();
    }
}
