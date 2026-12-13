package me.xjqsh.lesraisinsarmor.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

/**
 * Identity of one effect contribution. The stable key includes the source location so two
 * identical effects from different armor pieces, suits, or installed plugin slots never collapse
 * into one. The state key is local to the stack that owns the runtime state.
 */
public sealed interface EffectSource {
    String effectKey();

    /**
     * Globally unique inside the player's current equipment set. Used for contribution dedupe and
     * attribute modifier IDs.
     */
    String stableKey();

    /**
     * Key used inside the owner stack's {@code lrarmor:effect_states} component.
     */
    String stateKey();

    ArmorItem.Type armorSlot();

    SourceKind sourceKind();

    enum SourceKind {
        INNATE,
        SUIT,
        PLUGIN
    }

    record Innate(ArmorItem.Type armorSlot, ResourceLocation armorItem, String effectKey) implements EffectSource {
        @Override
        public String stableKey() {
            return "innate/" + armorSlot.getName() + "/" + armorItem + "/" + effectKey;
        }

        @Override
        public String stateKey() {
            return "innate/" + effectKey;
        }

        @Override
        public SourceKind sourceKind() {
            return SourceKind.INNATE;
        }
    }

    record Suit(ResourceLocation suit, ArmorItem.Type armorSlot, String effectKey) implements EffectSource {
        @Override
        public String stableKey() {
            return "suit/" + suit + "/" + effectKey;
        }

        @Override
        public String stateKey() {
            return "suit/" + effectKey;
        }

        @Override
        public SourceKind sourceKind() {
            return SourceKind.SUIT;
        }
    }

    record Plugin(ArmorItem.Type armorSlot, String pluginSlot, ResourceLocation armorItem,
            ResourceLocation pluginItem, String effectKey) implements EffectSource {
        @Override
        public String stableKey() {
            return "plugin/" + armorSlot.getName() + "/" + pluginSlot + "/" + armorItem + "/"
                    + pluginItem + "/" + effectKey;
        }

        @Override
        public String stateKey() {
            return "plugin/" + effectKey;
        }

        @Override
        public SourceKind sourceKind() {
            return SourceKind.PLUGIN;
        }
    }
}
