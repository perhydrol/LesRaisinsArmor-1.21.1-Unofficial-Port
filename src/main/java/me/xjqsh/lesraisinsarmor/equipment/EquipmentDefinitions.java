package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Read-only definition and tag lookup used by equipment resolution. The production implementation
 * reads item data maps and the synchronized suit registry; tests supply an in-memory map.
 *
 * <p>{@link #suitRules()} exposes every candidate rule without touching game globals. Production
 * caches the index per synchronized registry instance so a datapack reload naturally replaces it.</p>
 */
public interface EquipmentDefinitions {
    @Nullable
    ArmorDefinition armor(ResourceLocation itemId);

    @Nullable
    PluginDefinition plugin(ResourceLocation itemId);

    @Nullable
    SuitDefinition suit(ResourceLocation suitId);

    boolean isItemInTag(ResourceLocation itemId, TagKey<Item> tag);

    default List<SuitRule> suitRules() {
        return List.of();
    }

    record SuitRule(ResourceLocation id, SuitDefinition definition) {
    }
}
