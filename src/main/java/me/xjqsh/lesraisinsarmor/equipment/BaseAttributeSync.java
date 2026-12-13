package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.item.ArmorModifierIds;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * Datapack reload repair for vanilla-owned base armor attributes. Normal equipment changes are
 * handled by vanilla; only a reload where the stack identity does not change needs this targeted
 * refresh. It never manages dynamic effect modifiers.
 */
public final class BaseAttributeSync {
    private static final List<Holder<Attribute>> BASE_ATTRIBUTES = List.of(
            Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.KNOCKBACK_RESISTANCE);

    private BaseAttributeSync() {
    }

    public static void repair(ServerPlayer player) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof LrArmorItem armor)) {
                continue;
            }

            for (Holder<Attribute> attribute : BASE_ATTRIBUTES) {
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance != null) {
                    instance.removeModifier(ArmorModifierIds.base(armor, attribute));
                }
            }

            ItemAttributeModifiers desired = stack.getAttributeModifiers();
            desired.forEach(slot, (attribute, modifier) -> apply(player, attribute, modifier));
        }
    }

    private static void apply(ServerPlayer player, Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier existing = instance.getModifier(modifier.id());
        if (existing != null && existing.amount() == modifier.amount()
                && existing.operation() == modifier.operation()) {
            return;
        }
        if (existing != null) {
            instance.removeModifier(modifier.id());
        }
        instance.addTransientModifier(modifier);
    }
}
