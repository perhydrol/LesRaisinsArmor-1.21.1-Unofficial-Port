package me.xjqsh.lesraisinsarmor.plugin;

import net.minecraft.world.item.ItemStack;

/**
 * Pure inventory-space check shared by plugin install/remove transactions. Keeping it free of
 * ServerPlayer makes the refusal path testable without a running game.
 */
public final class PluginInventory {
    private PluginInventory() {
    }

    public static boolean canFit(Iterable<ItemStack> items, Iterable<ItemStack> offhand, ItemStack stack) {
        return canFit(items, stack) || canFit(offhand, stack);
    }

    private static boolean canFit(Iterable<ItemStack> slots, ItemStack stack) {
        if (stack.isDamaged()) {
            for (ItemStack slot : slots) {
                if (slot.isEmpty()) {
                    return true;
                }
            }
            return false;
        }
        for (ItemStack slot : slots) {
            if (slot.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slot, stack)
                    && slot.getCount() + stack.getCount() <= slot.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }
}
