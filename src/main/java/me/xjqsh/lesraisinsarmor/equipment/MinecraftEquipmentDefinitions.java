package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.ModRegistries;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Live definition lookup. Item definitions come from synchronized registry data maps; suit
 * definitions come from the synchronized {@code lrarmor:suit} data-pack registry.
 */
public record MinecraftEquipmentDefinitions(RegistryAccess registries) implements EquipmentDefinitions {
    @Override
    public @Nullable ArmorDefinition armor(ResourceLocation itemId) {
        return BuiltInRegistries.ITEM.getHolder(itemId)
                .map(ArmorDataMaps::armor)
                .orElse(null);
    }

    @Override
    public @Nullable PluginDefinition plugin(ResourceLocation itemId) {
        return BuiltInRegistries.ITEM.getHolder(itemId)
                .map(ArmorDataMaps::plugin)
                .orElse(null);
    }

    @Override
    public @Nullable SuitDefinition suit(ResourceLocation suitId) {
        return registries.registry(ModRegistries.SUIT)
                .map(registry -> registry.get(suitId))
                .orElse(null);
    }

    @Override
    public boolean isItemInTag(ResourceLocation itemId, TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getHolder(itemId).map(holder -> holder.is(tag)).orElse(false);
    }
}
