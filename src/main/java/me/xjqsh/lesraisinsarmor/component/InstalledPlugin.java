package me.xjqsh.lesraisinsarmor.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/**
 * A stable slot ID and an immutable snapshot of one plugin stack. The internal stack is never
 * exposed; callers that need an item receive a copy. Equality compares slot and item content, not
 * the mutable object identity.
 */
public final class InstalledPlugin {
    private record Raw(String slot, ItemStack stack) {
    }

    private static final Codec<Raw> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("slot").forGetter(Raw::slot),
            ItemStack.CODEC.fieldOf("item").forGetter(Raw::stack))
            .apply(instance, Raw::new));

    public static final Codec<InstalledPlugin> CODEC = RAW_CODEC.flatXmap(
            raw -> {
                try {
                    return com.mojang.serialization.DataResult.success(new InstalledPlugin(raw.slot, raw.stack));
                } catch (IllegalArgumentException exception) {
                    return com.mojang.serialization.DataResult.error(exception::getMessage);
                }
            },
            plugin -> com.mojang.serialization.DataResult.success(new Raw(plugin.slot, plugin.copyStack())));

    public static final StreamCodec<RegistryFriendlyByteBuf, InstalledPlugin> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, InstalledPlugin::slot,
            ItemStack.STREAM_CODEC, InstalledPlugin::copyStack,
            InstalledPlugin::new);

    private final String slot;
    private final ItemStack stack;

    public InstalledPlugin(String slot, ItemStack stack) {
        if (!ArmorDefinition.isValidSlotId(slot)) {
            throw new IllegalArgumentException("Invalid installed plugin slot id: " + slot);
        }
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) {
            throw new IllegalArgumentException("Installed plugin snapshot must be one non-empty item");
        }
        if (stack.has(ModDataComponents.INSTALLED_PLUGINS.get())) {
            throw new IllegalArgumentException("Installed plugin snapshots must not contain nested plugins");
        }
        this.slot = slot;
        this.stack = stack.copy();
    }

    /**
     * Creates an immutable snapshot. A nested plugin component is rejected instead of silently
     * stripped, so the caller can report the invalid install before consuming the held item.
     */
    public static InstalledPlugin of(String slot, ItemStack stack) {
        return new InstalledPlugin(slot, stack.copyWithCount(1));
    }

    public String slot() {
        return slot;
    }

    public ItemStack copyStack() {
        return stack.copy();
    }

    public ResourceLocation itemId() {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    public boolean matchesItem(ResourceLocation itemId) {
        return itemId.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public EffectStates effectStates() {
        return stack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY);
    }

    public InstalledPlugin withEffectStates(EffectStates states) {
        ItemStack copy = stack.copy();
        if (states == null || states.isEmpty()) {
            copy.remove(ModDataComponents.EFFECT_STATES.get());
        } else {
            copy.set(ModDataComponents.EFFECT_STATES.get(), states);
        }
        return new InstalledPlugin(slot, copy);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof InstalledPlugin plugin
                && slot.equals(plugin.slot)
                && ItemStack.isSameItemSameComponents(stack, plugin.stack);
    }

    @Override
    public int hashCode() {
        return Objects.hash(slot, ItemStack.hashItemAndComponents(stack));
    }

    @Override
    public String toString() {
        return "InstalledPlugin[" + slot + ", " + stack.getItem() + "]";
    }
}
