package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.component.PluginAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Reads the four humanoid armor slots into pure input records. This is the only equipment-reading
 * code that touches ItemStack; effect resolution and damage math stay independent of it.
 */
public final class LivingEquipmentReader {
    private LivingEquipmentReader() {
    }

    public static List<RawArmor> read(LivingEntity entity) {
        return readSlots(entity::getItemBySlot);
    }

    public static List<RawArmor> readSlots(Function<EquipmentSlot, ItemStack> equipment) {
        List<RawArmor> result = new ArrayList<>(4);
        for (ArmorItem.Type type : ArmorSlots.HUMANOID) {
            EquipmentSlot slot = type.getSlot();
            ItemStack stack = equipment.apply(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            result.add(new RawArmor(type, itemId, readPlugins(stack)));
        }
        return result;
    }

    private static List<RawArmor.RawPlugin> readPlugins(ItemStack stack) {
        InstalledPlugins plugins = PluginAccess.read(stack);
        if (plugins.isEmpty()) {
            return List.of();
        }
        List<RawArmor.RawPlugin> result = new ArrayList<>(plugins.entries().size());
        for (InstalledPlugin plugin : plugins.entries()) {
            result.add(new RawArmor.RawPlugin(plugin.slot(), plugin.itemId()));
        }
        return result;
    }
}
