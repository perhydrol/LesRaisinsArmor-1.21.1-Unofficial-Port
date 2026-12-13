package me.xjqsh.lesraisinsarmor.data;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ArmorDataMaps {
    private ArmorDataMaps() {
    }

    @Nullable
    public static ArmorDefinition armor(ItemStack stack) {
        return stack.getItemHolder().getData(ModDataMaps.ARMOR);
    }

    @Nullable
    public static ArmorDefinition armor(Item item) {
        return BuiltInRegistries.ITEM.wrapAsHolder(item).getData(ModDataMaps.ARMOR);
    }

    @Nullable
    public static ArmorDefinition armor(Holder<Item> item) {
        return item.getData(ModDataMaps.ARMOR);
    }

    @Nullable
    public static PluginDefinition plugin(ItemStack stack) {
        return stack.getItemHolder().getData(ModDataMaps.PLUGIN);
    }

    @Nullable
    public static PluginDefinition plugin(Item item) {
        return BuiltInRegistries.ITEM.wrapAsHolder(item).getData(ModDataMaps.PLUGIN);
    }

    @Nullable
    public static PluginDefinition plugin(Holder<Item> item) {
        return item.getData(ModDataMaps.PLUGIN);
    }
}
