package me.xjqsh.lesraisinsarmor.component;

import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * The only write path for the installed-plugin component. Every update copies the armor stack,
 * replaces the whole immutable component value and returns a new stack for the caller to commit.
 */
public final class PluginAccess {
    private PluginAccess() {
    }

    public static InstalledPlugins read(ItemStack armor) {
        return armor.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY);
    }

    public static ItemStack withPlugins(ItemStack armor, InstalledPlugins plugins) {
        ItemStack copy = armor.copy();
        if (plugins == null || plugins.isEmpty()) {
            copy.remove(ModDataComponents.INSTALLED_PLUGINS.get());
        } else {
            copy.set(ModDataComponents.INSTALLED_PLUGINS.get(), plugins);
        }
        return copy;
    }
}
