package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable result of equipment parsing. It contains no ItemStack references and can be reused for
 * any number of effect contributions within the same refresh or damage event.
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

    public int suitPartCount(ResourceLocation suitId) {
        return suit(suitId).map(SuitStatus::count).orElse(0);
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

    /** Current parts of one suit. A missing suit definition never satisfies the effect condition. */
    public record SuitStatus(ResourceLocation suitId, @Nullable SuitDefinition definition,
            Set<ArmorItem.Type> parts) {
        public SuitStatus {
            parts = parts == null ? Set.of() : Set.copyOf(parts);
        }

        public boolean complete() {
            return definition != null && definition.isComplete(parts);
        }

        public int count() {
            return parts.size();
        }

        public int requiredCount() {
            return definition == null ? 4 : definition.requiredParts().size();
        }
    }
}
