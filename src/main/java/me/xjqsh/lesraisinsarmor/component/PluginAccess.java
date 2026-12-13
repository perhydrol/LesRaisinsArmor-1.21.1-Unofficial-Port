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
        writeInPlace(copy, plugins);
        return copy;
    }

    /**
     * Replaces the component on the provided stack without copying it. Callers use this only on the
     * live stack returned by {@code getItemBySlot}, then synchronize the slot themselves.
     */
    public static void writeInPlace(ItemStack armor, InstalledPlugins plugins) {
        if (plugins == null || plugins.isEmpty()) {
            armor.remove(ModDataComponents.INSTALLED_PLUGINS.get());
        } else {
            armor.set(ModDataComponents.INSTALLED_PLUGINS.get(), plugins);
        }
    }
}
