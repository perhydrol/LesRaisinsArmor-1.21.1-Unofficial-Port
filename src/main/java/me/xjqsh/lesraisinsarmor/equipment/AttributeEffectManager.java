package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.item.ArmorModifierIds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The single writer for dynamic (non-vanilla-item) attribute contributions. It only removes IDs it
 * previously applied, verifies the live attribute instance before writing, and never re-adds an
 * unchanged modifier.
 */
public final class AttributeEffectManager {
    private static final Map<Player, Map<ResourceLocation, AttributeDiff.AttributeDesired>> APPLIED = new WeakHashMap<>();

    private AttributeEffectManager() {
    }

    public static void apply(Player player, Iterable<EffectContribution> contributions) {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> desired = collect(contributions);
        Map<ResourceLocation, AttributeDiff.AttributeDesired> previous = APPLIED.getOrDefault(player, Map.of());

        List<AttributeDiff.AttributeDesired> removals = AttributeDiff.removals(previous, desired);
        for (AttributeDiff.AttributeDesired removal : removals) {
            remove(player, removal);
        }

        for (AttributeDiff.AttributeDesired next : desired.values()) {
            Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(next.attribute()).orElse(null);
            if (attribute == null) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            AttributeModifier existing = instance.getModifier(next.modifierId());
            if (existing != null && matches(existing, next)) {
                continue;
            }
            if (existing != null) {
                instance.removeModifier(next.modifierId());
            }
            instance.addTransientModifier(new AttributeModifier(
                    next.modifierId(), next.amount(), next.operation()));
        }

        if (desired.isEmpty()) {
            APPLIED.remove(player);
        } else {
            APPLIED.put(player, desired);
        }
    }

    public static void clear(Player player) {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> previous = APPLIED.remove(player);
        if (previous == null) {
            return;
        }
        previous.values().forEach(removal -> remove(player, removal));
    }

    public static void clearAll() {
        APPLIED.clear();
    }

    private static Map<ResourceLocation, AttributeDiff.AttributeDesired> collect(Iterable<EffectContribution> contributions) {
        Map<ResourceLocation, AttributeDiff.AttributeDesired> result = new LinkedHashMap<>();
        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.Attribute attribute)) {
                continue;
            }
            if (BuiltInRegistries.ATTRIBUTE.getHolder(attribute.attribute()).isEmpty()) {
                continue;
            }
            ResourceLocation id = ArmorModifierIds.effect(contribution.source(), attribute.attribute());
            AttributeDiff.AttributeDesired desired = new AttributeDiff.AttributeDesired(id, attribute.attribute(), attribute.amount(),
                    attribute.operation());
            AttributeDiff.AttributeDesired existing = result.putIfAbsent(id, desired);
            if (existing != null && !existing.equals(desired)) {
                LesRaisinsArmor.LOGGER.warn("Duplicate attribute modifier id {} from {}; keeping the first value",
                        id, contribution.key());
            }
        }
        return result;
    }

    private static void remove(Player player, AttributeDiff.AttributeDesired removal) {
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(removal.attribute()).orElse(null);
        if (attribute == null) {
            return;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.getModifier(removal.modifierId()) != null) {
            instance.removeModifier(removal.modifierId());
        }
    }

    private static boolean matches(AttributeModifier actual, AttributeDiff.AttributeDesired desired) {
        return Double.compare(actual.amount(), desired.amount()) == 0
                && actual.operation() == desired.operation();
    }
}
