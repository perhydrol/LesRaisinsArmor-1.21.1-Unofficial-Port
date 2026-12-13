package me.xjqsh.lesraisinsarmor.equipment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.util.List;

/**
 * Pure input for one occupied armor slot. The player adapter extracts the item ID and installed
 * plugin identities; no mutable ItemStack enters the resolver.
 */
public record RawArmor(ArmorItem.Type slot, ResourceLocation itemId, List<RawPlugin> plugins) {
    public RawArmor {
        plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    public record RawPlugin(String slot, ResourceLocation itemId) {
    }
}
