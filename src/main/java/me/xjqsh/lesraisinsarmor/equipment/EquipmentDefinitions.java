package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Read-only definition and tag lookup used by equipment resolution. The production implementation
 * reads item data maps and the synchronized suit registry; tests supply an in-memory map.
 */
public interface EquipmentDefinitions {
    @Nullable
    ArmorDefinition armor(ResourceLocation itemId);

    @Nullable
    PluginDefinition plugin(ResourceLocation itemId);

    @Nullable
    SuitDefinition suit(ResourceLocation suitId);

    boolean isItemInTag(ResourceLocation itemId, TagKey<Item> tag);
}
