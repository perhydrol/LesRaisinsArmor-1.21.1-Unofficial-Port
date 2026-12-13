package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginFilter;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentDefinitions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory definition source used by unit tests. It deliberately has no registry or level access.
 */
public final class TestDefinitions implements EquipmentDefinitions {
    public static final ResourceLocation SOUND_ID = id("test", "sound");
    private static final net.minecraft.core.Holder<SoundEvent> SOUND =
            net.minecraft.core.Holder.direct(SoundEvent.createVariableRangeEvent(SOUND_ID));

    private final Map<ResourceLocation, ArmorDefinition> armor = new HashMap<>();
    private final Map<ResourceLocation, PluginDefinition> plugins = new HashMap<>();
    private final Map<ResourceLocation, SuitDefinition> suits = new HashMap<>();
    private final Map<TagKey<Item>, Set<ResourceLocation>> tags = new HashMap<>();

    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation id(String path) {
        return id("lrarmor", path);
    }

    public TestDefinitions armor(String itemPath, String suit, ArmorItem.Type slot, List<String> slots,
            List<EffectSpec> effects) {
        return armor(itemPath, suit, slot, slots, Optional.empty(), effects);
    }

    public TestDefinitions armor(String itemPath, String suit, ArmorItem.Type slot, List<String> slots,
            Optional<List<PluginFilter>> whitelist, List<EffectSpec> effects) {
        ResourceLocation itemId = id(itemPath);
        armor.put(itemId, new ArmorDefinition(suit, slot, 0, 0, 0, 0, 1, SOUND, Ingredient.EMPTY,
                slots, effects, whitelist));
        return this;
    }

    public TestDefinitions plugin(String itemPath, ResourceLocation behavior, Map<String, String> params,
            List<ArmorItem.Type> parts) {
        return plugin(itemPath, behavior, params, List.of("main"), parts);
    }

    public TestDefinitions plugin(String itemPath, ResourceLocation behavior, Map<String, String> params,
            List<String> slots, List<ArmorItem.Type> parts) {
        plugins.put(id(itemPath), new PluginDefinition(behavior, params, slots, List.of(), parts));
        return this;
    }

    public TestDefinitions suit(String suitPath, SuitDefinition definition) {
        suits.put(id(suitPath), definition);
        return this;
    }

    @Override
    public List<SuitRule> suitRules() {
        return suits.entrySet().stream()
                .map(entry -> new SuitRule(entry.getKey(), entry.getValue()))
                .sorted(java.util.Comparator.comparing(rule -> rule.id().toString()))
                .toList();
    }

    public TestDefinitions tag(String tagPath, String... itemPaths) {
        Set<ResourceLocation> items = Arrays.stream(itemPaths).map(TestDefinitions::id)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        tags.put(TagKey.create(net.minecraft.core.registries.Registries.ITEM, id(tagPath)), items);
        return this;
    }

    @Override
    public ArmorDefinition armor(ResourceLocation itemId) {
        return armor.get(itemId);
    }

    @Override
    public PluginDefinition plugin(ResourceLocation itemId) {
        return plugins.get(itemId);
    }

    @Override
    public SuitDefinition suit(ResourceLocation suitId) {
        return suits.get(suitId);
    }

    @Override
    public boolean isItemInTag(ResourceLocation itemId, TagKey<Item> tag) {
        return tags.getOrDefault(tag, Set.of()).contains(itemId);
    }
}
