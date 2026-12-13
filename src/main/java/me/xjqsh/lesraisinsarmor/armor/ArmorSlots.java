package me.xjqsh.lesraisinsarmor.armor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;

import java.util.List;
import java.util.Optional;

/**
 * The four humanoid armor slots supported by the mod. {@link ArmorItem.Type#values()} also
 * contains {@link ArmorItem.Type#BODY}; iterating it would register or query a fifth slot.
 */
public final class ArmorSlots {
    public static final List<ArmorItem.Type> HUMANOID = List.of(
            ArmorItem.Type.HELMET,
            ArmorItem.Type.CHESTPLATE,
            ArmorItem.Type.LEGGINGS,
            ArmorItem.Type.BOOTS);

    public static final List<EquipmentSlot> EQUIPMENT = HUMANOID.stream()
            .map(ArmorItem.Type::getSlot)
            .toList();

    private ArmorSlots() {
    }

    public static Optional<ArmorItem.Type> byName(String name) {
        for (ArmorItem.Type type : HUMANOID) {
            if (type.getName().equals(name)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
