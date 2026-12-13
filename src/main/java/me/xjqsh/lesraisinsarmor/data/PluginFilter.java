package me.xjqsh.lesraisinsarmor.data;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * One entry of an armor piece plugin whitelist. A leading {@code #} marks an item tag; otherwise
 * the value is a concrete item ID. Matching is evaluated against the current item registry and
 * tags, so a data pack reload can change the result without touching installed plugin stacks.
 */
public record PluginFilter(ResourceLocation id, boolean tag) {
    public static final int MAX_FILTERS = 16;

    public static final Codec<PluginFilter> CODEC = Codec.STRING
            .comapFlatMap(PluginFilter::parse, PluginFilter::serialize);

    public PluginFilter {
        if (id == null) {
            throw new IllegalArgumentException("Plugin filter id must not be null");
        }
    }

    public static PluginFilter item(ResourceLocation id) {
        return new PluginFilter(id, false);
    }

    public static PluginFilter tag(ResourceLocation id) {
        return new PluginFilter(id, true);
    }

    private static com.mojang.serialization.DataResult<PluginFilter> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return com.mojang.serialization.DataResult.error(() -> "Plugin filter must not be blank");
        }
        boolean tag = raw.charAt(0) == '#';
        ResourceLocation id = ResourceLocation.tryParse(tag ? raw.substring(1) : raw);
        if (id == null) {
            return com.mojang.serialization.DataResult.error(() -> "Invalid plugin filter: " + raw);
        }
        return com.mojang.serialization.DataResult.success(new PluginFilter(id, tag));
    }

    public String serialize() {
        return tag ? "#" + id : id.toString();
    }

    public TagKey<Item> tagKey() {
        return TagKey.create(Registries.ITEM, id);
    }

    public boolean matches(ResourceLocation itemId, TagLookup lookup) {
        return tag ? lookup.isInTag(itemId, tagKey()) : id.equals(itemId);
    }

    @FunctionalInterface
    public interface TagLookup {
        boolean isInTag(ResourceLocation itemId, TagKey<Item> tag);
    }
}
