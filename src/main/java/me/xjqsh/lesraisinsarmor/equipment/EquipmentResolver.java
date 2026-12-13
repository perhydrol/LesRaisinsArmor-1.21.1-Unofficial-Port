package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns raw armor slot inputs into an immutable snapshot. The function only reads definitions and
 * never mutates an entity, inventory or item stack.
 *
 * <p>Suit rules are evaluated against the appearance suit of every equipped piece. Mixed rules
 * therefore work without changing the appearance identity. Complete rules in one exclusive group
 * are reduced to the highest priority rule; equal priority resolves deterministically by rule ID
 * and is reported as a data problem. Effects only come from winning rules.</p>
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
        Map<ArmorItem.Type, ResourceLocation> appearanceBySlot = new EnumMap<>(ArmorItem.Type.class);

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
            appearanceBySlot.put(slot, definition.suitId());
        }

        List<EquipmentSnapshot.SuitStatus> suits = resolveSuits(definitions, appearanceBySlot, problems);
        return new EquipmentSnapshot(pieces, suits, problems);
    }

    private static List<EquipmentSnapshot.SuitStatus> resolveSuits(EquipmentDefinitions definitions,
            Map<ArmorItem.Type, ResourceLocation> appearanceBySlot, List<String> problems) {
        Map<ResourceLocation, SuitDefinition> rules = new LinkedHashMap<>();
        for (EquipmentDefinitions.SuitRule rule : definitions.suitRules()) {
            if (rule != null && rule.id() != null && rule.definition() != null) {
                rules.put(rule.id(), rule.definition());
            }
        }
        // Compatibility for old data packs that only define rules keyed by the appearance suit.
        for (ResourceLocation appearance : appearanceBySlot.values()) {
            if (!rules.containsKey(appearance)) {
                SuitDefinition definition = definitions.suit(appearance);
                if (definition != null) {
                    rules.put(appearance, definition);
                }
            }
        }
        if (rules.isEmpty()) {
            return List.of();
        }

        List<MutableStatus> candidates = new ArrayList<>();
        for (Map.Entry<ResourceLocation, SuitDefinition> entry : rules.entrySet()) {
            ResourceLocation ruleId = entry.getKey();
            SuitDefinition definition = entry.getValue();
            Set<ArmorItem.Type> satisfied = EnumSet.noneOf(ArmorItem.Type.class);
            for (ArmorItem.Type part : definition.requiredParts()) {
                ResourceLocation appearance = appearanceBySlot.get(part);
                if (appearance != null && definition.accepts(ruleId, part, appearance)) {
                    satisfied.add(part);
                }
            }
            if (satisfied.isEmpty()) {
                continue;
            }
            boolean complete = definition.isComplete(ruleId, appearanceBySlot);
            candidates.add(new MutableStatus(ruleId, definition, satisfied, complete));
        }

        // Highest priority wins inside each non-empty exclusive group. Empty groups never compete.
        Map<String, List<MutableStatus>> groups = new LinkedHashMap<>();
        for (MutableStatus candidate : candidates) {
            if (candidate.complete && !candidate.definition.exclusiveGroup().isEmpty()) {
                groups.computeIfAbsent(candidate.definition.exclusiveGroup(), key -> new ArrayList<>())
                        .add(candidate);
            }
        }
        for (List<MutableStatus> group : groups.values()) {
            group.sort(Comparator.comparingInt((MutableStatus status) -> status.definition.priority())
                    .reversed()
                    .thenComparing(status -> status.suitId.toString()));
            MutableStatus winner = group.get(0);
            winner.winner = true;
            if (group.size() > 1 && group.get(1).definition.priority() == winner.definition.priority()) {
                problems.add("Suit rule priority tie in group " + winner.definition.exclusiveGroup()
                        + " between " + winner.suitId + " and " + group.get(1).suitId
                        + "; using " + winner.suitId);
            }
        }

        List<EquipmentSnapshot.SuitStatus> result = new ArrayList<>(candidates.size());
        candidates.sort(Comparator.comparing(status -> status.suitId.toString()));
        for (MutableStatus candidate : candidates) {
            boolean winner = candidate.complete
                    && (candidate.definition.exclusiveGroup().isEmpty() || candidate.winner);
            result.add(new EquipmentSnapshot.SuitStatus(candidate.suitId, candidate.definition,
                    candidate.parts, candidate.complete, winner));
        }
        return List.copyOf(result);
    }

    private static final class MutableStatus {
        private final ResourceLocation suitId;
        private final SuitDefinition definition;
        private final Set<ArmorItem.Type> parts;
        private final boolean complete;
        private boolean winner;

        private MutableStatus(ResourceLocation suitId, SuitDefinition definition, Set<ArmorItem.Type> parts,
                boolean complete) {
            this.suitId = suitId;
            this.definition = definition;
            this.parts = Set.copyOf(parts);
            this.complete = complete;
        }
    }
}
