package me.xjqsh.lesraisinsarmor.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * A stable slot ID plus an immutable snapshot of the installed plugin item. The snapshot keeps
 * the item identity and all persistent components so removal can restore the original item.
 */
public record InstalledPlugin(String slot, ItemStack stack) {
    public static final Codec<InstalledPlugin> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("slot").forGetter(InstalledPlugin::slot),
            ItemStack.CODEC.fieldOf("item").forGetter(InstalledPlugin::stack))
            .apply(instance, InstalledPlugin::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InstalledPlugin> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, InstalledPlugin::slot,
            ItemStack.STREAM_CODEC, InstalledPlugin::stack,
            InstalledPlugin::new);

    public InstalledPlugin {
        if (!ArmorDefinition.isValidSlotId(slot)) {
            throw new IllegalArgumentException("Invalid installed plugin slot id: " + slot);
        }
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) {
            throw new IllegalArgumentException("Installed plugin snapshot must be one non-empty item");
        }
        if (stack.has(ModDataComponents.INSTALLED_PLUGINS.get())) {
            throw new IllegalArgumentException("Installed plugin snapshots must not contain nested plugins");
        }
        stack = stack.copy();
    }

    public static InstalledPlugin of(String slot, ItemStack stack) {
        ItemStack snapshot = stack.copyWithCount(1);
        snapshot.remove(ModDataComponents.INSTALLED_PLUGINS.get());
        return new InstalledPlugin(slot, snapshot);
    }
}
