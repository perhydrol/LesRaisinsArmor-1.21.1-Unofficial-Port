package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns raw armor slot inputs into an immutable snapshot. The function only reads definitions and
 * never mutates an entity, inventory or item stack.
 */
public final class EquipmentResolver {
    private EquipmentResolver() {
    }

    public static EquipmentSnapshot resolve(List<RawArmor> rawArmor, EquipmentDefinitions definitions) {
        Map<ArmorItem.Type, RawArmor> bySlot = new EnumMap<>(ArmorItem.Type.class);
        for (RawArmor raw : rawArmor == null ? List.<RawArmor>of() : rawArmor) {
            if (raw != null && ArmorSlots.HUMANOID.contains(raw.slot())) {
                bySlot.put(raw.slot(), raw);
            }
        }

        List<EquipmentSnapshot.ArmorPiece> pieces = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        Map<ResourceLocation, Set<ArmorItem.Type>> suitParts = new LinkedHashMap<>();

        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            RawArmor raw = bySlot.get(slot);
            if (raw == null) {
                continue;
            }
            ArmorDefinition definition = definitions.armor(raw.itemId());
            if (definition == null) {
                if (LesRaisinsArmor.MOD_ID.equals(raw.itemId().getNamespace())) {
                    problems.add("Missing armor definition for " + raw.itemId() + " in " + slot.getName());
                }
                continue;
            }
            if (definition.slot() != slot) {
                problems.add("Armor definition " + raw.itemId() + " declares slot " + definition.slot().getName()
                        + " but is equipped in " + slot.getName());
                continue;
            }

            List<EquipmentSnapshot.PluginView> plugins = new ArrayList<>();
            for (RawArmor.RawPlugin plugin : raw.plugins()) {
                PluginDefinition pluginDefinition = definitions.plugin(plugin.itemId());
                PluginValidation validation = PluginValidator.validate(
                        definition, plugin.slot(), pluginDefinition, plugin.itemId(), definitions);
                if (!validation.ok()) {
                    problems.add("Installed plugin " + plugin.itemId() + " in " + raw.itemId() + "/"
                            + plugin.slot() + " is inactive: " + validation.display());
                }
                plugins.add(new EquipmentSnapshot.PluginView(plugin.slot(), plugin.itemId(), pluginDefinition, validation));
            }

            pieces.add(new EquipmentSnapshot.ArmorPiece(slot, raw.itemId(), definition, plugins));
            suitParts.computeIfAbsent(definition.suitId(), key -> EnumSet.noneOf(ArmorItem.Type.class))
                    .add(slot);
        }

        List<EquipmentSnapshot.SuitStatus> suits = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Set<ArmorItem.Type>> entry : suitParts.entrySet()) {
            SuitDefinition definition = definitions.suit(entry.getKey());
            suits.add(new EquipmentSnapshot.SuitStatus(entry.getKey(), definition, entry.getValue()));
        }

        return new EquipmentSnapshot(pieces, suits, problems);
    }

}
