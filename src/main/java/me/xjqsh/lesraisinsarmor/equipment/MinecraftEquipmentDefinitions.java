package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.ModRegistries;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Live definition lookup. Item definitions come from synchronized registry data maps; suit
 * definitions come from the synchronized {@code lrarmor:suit} data-pack registry.
 */
public record MinecraftEquipmentDefinitions(RegistryAccess registries) implements EquipmentDefinitions {
    private static final Map<Registry<SuitDefinition>, List<SuitRule>> RULE_INDEX = new WeakHashMap<>();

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

    @Override
    public List<SuitRule> suitRules() {
        Registry<SuitDefinition> registry = registries.registry(ModRegistries.SUIT).orElse(null);
        if (registry == null) {
            return List.of();
        }
        synchronized (RULE_INDEX) {
            return RULE_INDEX.computeIfAbsent(registry, MinecraftEquipmentDefinitions::buildRuleIndex);
        }
    }

    private static List<SuitRule> buildRuleIndex(Registry<SuitDefinition> registry) {
        List<SuitRule> rules = new ArrayList<>();
        registry.entrySet().forEach(entry -> rules.add(new SuitRule(entry.getKey().location(), entry.getValue())));
        rules.sort(Comparator.comparing(rule -> rule.id().toString()));
        return List.copyOf(rules);
    }
}
