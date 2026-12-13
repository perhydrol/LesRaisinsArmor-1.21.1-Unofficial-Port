package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable result of equipment parsing. It contains no ItemStack references and can be reused for
 * any number of effect contributions within the same refresh or damage event.
 *
 * <p>Suit entries contain every candidate rule that has at least one matching part. Only entries
 * with {@link SuitStatus#winner()} contribute effects. Appearance suit counts are separate from
 * rule identity so mixed suits do not need to pretend their carrier belongs to one series.</p>
 */
public record EquipmentSnapshot(List<ArmorPiece> pieces, List<SuitStatus> suits, List<String> problems) {
    public EquipmentSnapshot {
        pieces = pieces == null ? List.of() : List.copyOf(pieces);
        suits = suits == null ? List.of() : List.copyOf(suits);
        problems = problems == null ? List.of() : List.copyOf(problems);
    }

    public Optional<ArmorPiece> piece(ArmorItem.Type slot) {
        return pieces.stream().filter(piece -> piece.slot() == slot).findFirst();
    }

    public Optional<SuitStatus> suit(ResourceLocation suitId) {
        return suits.stream().filter(status -> status.suitId().equals(suitId)).findFirst();
    }

    /** Appearance-series part count used by tooltips; not tied to a rule definition. */
    public int suitPartCount(ResourceLocation suitId) {
        int count = 0;
        for (ArmorPiece piece : pieces) {
            if (piece.suitId().equals(suitId)) {
                count++;
            }
        }
        return count;
    }

    public Optional<SuitStatus> winningSuit(String exclusiveGroup) {
        return suits.stream().filter(status -> status.winner()
                && status.definition() != null
                && status.definition().exclusiveGroup().equals(exclusiveGroup)).findFirst();
    }

    /** Read-only view of one equipped mod armor piece and its installed plugins. */
    public record ArmorPiece(ArmorItem.Type slot, ResourceLocation itemId, ArmorDefinition definition,
            List<PluginView> plugins) {
        public ArmorPiece {
            plugins = plugins == null ? List.of() : List.copyOf(plugins);
        }

        public ResourceLocation suitId() {
            return definition.suitId();
        }
    }

    /** One installed plugin as seen by effect resolution; invalid plugins contribute nothing. */
    public record PluginView(String slot, ResourceLocation itemId, @Nullable PluginDefinition definition,
            PluginValidation validation) {
        public boolean active() {
            return definition != null && validation.ok();
        }
    }

    /**
     * One candidate suit rule. {@code parts} is the intersection of required parts that are
     * currently satisfied; {@code winner} means the rule is complete and was not displaced by a
     * higher-priority rule in the same exclusive group.
     */
    public record SuitStatus(ResourceLocation suitId, @Nullable SuitDefinition definition,
            Set<ArmorItem.Type> parts, boolean complete, boolean winner) {
        public SuitStatus {
            parts = parts == null ? Set.of() : Set.copyOf(parts);
        }

        public boolean contributes() {
            return complete && winner && definition != null;
        }

        public int count() {
            return parts.size();
        }

        public int requiredCount() {
            return definition == null ? 4 : definition.requiredParts().size();
        }

        public ArmorItem.Type carrierSlot() {
            return definition == null ? ArmorItem.Type.CHESTPLATE : definition.carrierSlot();
        }
    }

    /** Appearance series and required slot map used by suit rules. */
    public Map<ArmorItem.Type, ResourceLocation> appearanceBySlot() {
        java.util.EnumMap<ArmorItem.Type, ResourceLocation> map = new java.util.EnumMap<>(ArmorItem.Type.class);
        for (ArmorPiece piece : pieces) {
            map.put(piece.slot(), piece.suitId());
        }
        return map;
    }
}
