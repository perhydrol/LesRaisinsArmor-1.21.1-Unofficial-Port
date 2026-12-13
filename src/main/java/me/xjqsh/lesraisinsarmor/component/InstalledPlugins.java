package me.xjqsh.lesraisinsarmor.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The {@code lrarmor:installed_plugins} component value. The list is an immutable snapshot keyed
 * by stable slot ID; updating an armor piece replaces the whole component value.
 */
public record InstalledPlugins(List<InstalledPlugin> entries) {
    public static final int MAX_ENTRIES = 8;

    public static final InstalledPlugins EMPTY = new InstalledPlugins(List.of());

    private static final Codec<InstalledPlugins> INNER_CODEC = InstalledPlugin.CODEC
            .listOf()
            .flatXmap(InstalledPlugins::create, plugins -> DataResult.success(plugins.entries));

    public static final Codec<InstalledPlugins> CODEC = INNER_CODEC;

    private static final StreamCodec<RegistryFriendlyByteBuf, List<InstalledPlugin>> LIST_STREAM_CODEC =
            InstalledPlugin.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES));

    public static final StreamCodec<RegistryFriendlyByteBuf, InstalledPlugins> STREAM_CODEC =
            LIST_STREAM_CODEC.map(InstalledPlugins::new, InstalledPlugins::entries);

    public InstalledPlugins {
        if (entries == null || entries.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Installed plugin count exceeds " + MAX_ENTRIES);
        }
        for (InstalledPlugin entry : entries) {
            if (entry == null || !ArmorDefinition.isValidSlotId(entry.slot())) {
                throw new IllegalArgumentException("Invalid installed plugin slot id");
            }
        }
        if (entries.stream().map(InstalledPlugin::slot).distinct().count() != entries.size()) {
            throw new IllegalArgumentException("Duplicate installed plugin slot id");
        }
        entries = List.copyOf(entries);
    }

    private static DataResult<InstalledPlugins> create(List<InstalledPlugin> entries) {
        try {
            return DataResult.success(new InstalledPlugins(entries));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }

    public boolean has(String slot) {
        return get(slot).isPresent();
    }

    public Optional<InstalledPlugin> get(String slot) {
        return entries.stream().filter(entry -> entry.slot().equals(slot)).findFirst();
    }

    /**
     * Adds a plugin to an empty slot. Replacing an occupied slot requires the explicit
     * {@link #withReplaced(InstalledPlugin)} path so an accidental overwrite cannot lose an item.
     */
    public InstalledPlugins with(InstalledPlugin plugin) {
        if (has(plugin.slot())) {
            throw new IllegalArgumentException("Plugin slot already occupied: " + plugin.slot());
        }
        if (entries.size() >= MAX_ENTRIES) {
            throw new IllegalArgumentException("Installed plugin count exceeds " + MAX_ENTRIES);
        }
        List<InstalledPlugin> updated = new ArrayList<>(entries);
        updated.add(plugin);
        return new InstalledPlugins(updated);
    }

    /**
     * Explicit replacement used by an install-into-occupied-slot transaction. The caller must
     * return the previous plugin to the player before committing the updated armor.
     */
    public InstalledPlugins withReplaced(InstalledPlugin plugin) {
        List<InstalledPlugin> updated = new ArrayList<>(entries.size());
        boolean replaced = false;
        for (InstalledPlugin entry : entries) {
            if (entry.slot().equals(plugin.slot())) {
                updated.add(plugin);
                replaced = true;
            } else {
                updated.add(entry);
            }
        }
        if (!replaced) {
            if (entries.size() >= MAX_ENTRIES) {
                throw new IllegalArgumentException("Installed plugin count exceeds " + MAX_ENTRIES);
            }
            updated.add(plugin);
        }
        return new InstalledPlugins(updated);
    }

    public InstalledPlugins without(String slot) {
        List<InstalledPlugin> updated = entries.stream()
                .filter(entry -> !entry.slot().equals(slot))
                .toList();
        if (updated.size() == entries.size()) {
            throw new IllegalArgumentException("Plugin slot is not occupied: " + slot);
        }
        return new InstalledPlugins(updated);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
