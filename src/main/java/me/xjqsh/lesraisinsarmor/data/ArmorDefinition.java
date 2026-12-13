package me.xjqsh.lesraisinsarmor.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * One generated entry of {@code lrarmor:armor}. Values are read from the item registry data map;
 * they are never written to the shared {@link net.minecraft.world.item.Item} instance.
 */
public record ArmorDefinition(
        String suit,
        ArmorItem.Type slot,
        int defense,
        float toughness,
        float knockbackResistance,
        int enchantmentValue,
        int maxDurability,
        Holder<SoundEvent> equipSound,
        Ingredient repairIngredient,
        List<String> pluginSlots,
        List<EffectSpec> effects,
        Optional<List<PluginFilter>> pluginWhitelist) {

    public static final int MAX_PLUGIN_SLOTS = 4;
    public static final int MAX_SLOT_ID_LENGTH = 32;
    public static final int MAX_EFFECTS = 8;

    public static final Codec<ArmorDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("suit").forGetter(ArmorDefinition::suit),
            ArmorItem.Type.CODEC.fieldOf("slot").forGetter(ArmorDefinition::slot),
            Codec.INT.optionalFieldOf("defense", 0).forGetter(ArmorDefinition::defense),
            Codec.FLOAT.optionalFieldOf("toughness", 0.0F).forGetter(ArmorDefinition::toughness),
            Codec.FLOAT.optionalFieldOf("knockback_resistance", 0.0F).forGetter(ArmorDefinition::knockbackResistance),
            Codec.INT.optionalFieldOf("enchantment_value", 0).forGetter(ArmorDefinition::enchantmentValue),
            Codec.INT.optionalFieldOf("max_durability", 1).forGetter(ArmorDefinition::maxDurability),
            SoundEvent.CODEC.optionalFieldOf("equip_sound", SoundEvents.ARMOR_EQUIP_LEATHER)
                    .forGetter(ArmorDefinition::equipSound),
            Ingredient.CODEC.optionalFieldOf("repair_ingredient", Ingredient.EMPTY)
                    .forGetter(ArmorDefinition::repairIngredient),
            Codec.STRING.listOf().optionalFieldOf("plugin_slots", List.of("main"))
                    .forGetter(ArmorDefinition::pluginSlots),
            EffectSpec.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(ArmorDefinition::effects),
            PluginFilter.CODEC.listOf().optionalFieldOf("plugin_whitelist")
                    .forGetter(ArmorDefinition::pluginWhitelist))
            .apply(instance, ArmorDefinition::new));

    public ArmorDefinition {
        if (suit == null || suit.isBlank() || suit.length() > 64) {
            throw new IllegalArgumentException("Armor suit must be non-blank and at most 64 characters");
        }
        if (SuitId.tryParse(suit) == null) {
            throw new IllegalArgumentException("Invalid armor suit id: " + suit);
        }
        if (slot == null || slot == ArmorItem.Type.BODY || !ArmorSlots.HUMANOID.contains(slot)) {
            throw new IllegalArgumentException("Unsupported armor slot: " + slot);
        }
        if (defense < 0) {
            throw new IllegalArgumentException("Armor defense must not be negative: " + defense);
        }
        if (!Float.isFinite(toughness) || toughness < 0) {
            throw new IllegalArgumentException("Armor toughness must be a finite non-negative value: " + toughness);
        }
        if (!Float.isFinite(knockbackResistance) || knockbackResistance < 0) {
            throw new IllegalArgumentException(
                    "Armor knockback resistance must be a finite non-negative value: " + knockbackResistance);
        }
        if (enchantmentValue < 0) {
            throw new IllegalArgumentException("Armor enchantment value must not be negative: " + enchantmentValue);
        }
        if (maxDurability <= 0) {
            throw new IllegalArgumentException("Armor max durability must be positive: " + maxDurability);
        }
        if (equipSound == null || repairIngredient == null) {
            throw new IllegalArgumentException("Armor equip sound and repair ingredient must not be null");
        }
        if (pluginSlots == null || pluginSlots.size() > MAX_PLUGIN_SLOTS) {
            throw new IllegalArgumentException("Armor plugin slot count exceeds " + MAX_PLUGIN_SLOTS);
        }
        for (String pluginSlot : pluginSlots) {
            if (!isValidSlotId(pluginSlot)) {
                throw new IllegalArgumentException("Invalid armor plugin slot id: " + pluginSlot);
            }
        }
        if (pluginSlots.stream().distinct().count() != pluginSlots.size()) {
            throw new IllegalArgumentException("Duplicate armor plugin slot id in " + pluginSlots);
        }
        if (effects == null || effects.size() > MAX_EFFECTS) {
            throw new IllegalArgumentException("Armor effect count exceeds " + MAX_EFFECTS);
        }
        EffectSpec.validateList(effects, "armor " + slot);
        pluginSlots = List.copyOf(pluginSlots);
        effects = List.copyOf(effects);
        if (pluginWhitelist == null) {
            throw new IllegalArgumentException("Armor plugin whitelist must be absent or a list");
        }
        if (pluginWhitelist.isPresent()) {
            List<PluginFilter> filters = pluginWhitelist.get();
            if (filters == null || filters.size() > PluginFilter.MAX_FILTERS) {
                throw new IllegalArgumentException("Armor plugin whitelist exceeds " + PluginFilter.MAX_FILTERS);
            }
            if (filters.stream().map(PluginFilter::serialize).distinct().count() != filters.size()) {
                throw new IllegalArgumentException("Duplicate armor plugin whitelist entry");
            }
            pluginWhitelist = Optional.of(List.copyOf(filters));
        }
    }

    public static boolean isValidSlotId(@Nullable String slot) {
        return slot != null && slot.length() <= MAX_SLOT_ID_LENGTH
                && slot.matches("[a-z0-9_]+");
    }

    public ResourceLocation suitId() {
        return SuitId.parse(suit);
    }

    public int pluginCapacity() {
        return pluginSlots.size();
    }

    /**
     * {@code Optional.empty()} means the armor does not define a whitelist and accepts every
     * plugin that passes its own compatibility rules. A present empty list accepts nothing.
     */
    public boolean allowsPlugin(ResourceLocation pluginItem, PluginFilter.TagLookup tags) {
        if (pluginWhitelist.isEmpty()) {
            return true;
        }
        return pluginWhitelist.get().stream().anyMatch(filter -> filter.matches(pluginItem, tags));
    }
}
