package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.equipment.AttributeDiff.AttributeDesired;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.item.ArmorModifierIds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The single writer for dynamic (non-vanilla-item) attribute contributions. It only removes IDs it
 * previously applied, verifies the live attribute instance before writing, and never re-adds an
 * unchanged modifier. Entries are keyed by the entity instance, never by UUID, so a respawned
 * entity cannot inherit stale runtime records.
 */
public final class AttributeEffectManager {
    private static final Map<LivingEntity, Map<ResourceLocation, AttributeDesired>> APPLIED = new WeakHashMap<>();
    private static final java.util.Set<String> LOGGED_MISSING = new java.util.LinkedHashSet<>();

    private AttributeEffectManager() {
    }

    public static void apply(LivingEntity entity, Iterable<EffectContribution> contributions) {
        Map<ResourceLocation, AttributeDesired> desired = collect(contributions);
        Map<ResourceLocation, AttributeDesired> previous = APPLIED.getOrDefault(entity, Map.of());

        List<AttributeDesired> removals = AttributeDiff.removals(previous, desired);
        for (AttributeDesired removal : removals) {
            remove(entity, removal);
        }

        for (AttributeDesired next : desired.values()) {
            Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(next.attribute()).orElse(null);
            if (attribute == null) {
                continue;
            }
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) {
                logMissing(entity, next.attribute());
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
            APPLIED.remove(entity);
        } else {
            APPLIED.put(entity, desired);
        }
    }

    public static void clear(LivingEntity entity) {
        Map<ResourceLocation, AttributeDesired> previous = APPLIED.remove(entity);
        if (previous == null) {
            return;
        }
        previous.values().forEach(removal -> remove(entity, removal));
    }

    public static void clearAll() {
        APPLIED.clear();
    }

    private static Map<ResourceLocation, AttributeDesired> collect(Iterable<EffectContribution> contributions) {
        Map<ResourceLocation, AttributeDesired> result = new LinkedHashMap<>();
        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.Attribute attribute)) {
                continue;
            }
            if (BuiltInRegistries.ATTRIBUTE.getHolder(attribute.attribute()).isEmpty()) {
                continue;
            }
            ResourceLocation id = ArmorModifierIds.effect(contribution.source(), attribute.attribute());
            AttributeDesired desired = new AttributeDesired(id, attribute.attribute(), attribute.amount(),
                    attribute.operation());
            AttributeDesired existing = result.putIfAbsent(id, desired);
            if (existing != null && !existing.equals(desired)) {
                LesRaisinsArmor.LOGGER.warn("Duplicate attribute modifier id {} from {}; keeping the first value",
                        id, contribution.key());
            }
        }
        return result;
    }

    private static void remove(LivingEntity entity, AttributeDesired removal) {
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(removal.attribute()).orElse(null);
        if (attribute == null) {
            return;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null && instance.getModifier(removal.modifierId()) != null) {
            instance.removeModifier(removal.modifierId());
        }
    }

    private static boolean matches(AttributeModifier actual, AttributeDesired desired) {
        return Double.compare(actual.amount(), desired.amount()) == 0
                && actual.operation() == desired.operation();
    }

    private static void logMissing(LivingEntity entity, ResourceLocation attribute) {
        String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        String key = type + "/" + attribute;
        if (LOGGED_MISSING.size() >= 256) {
            LOGGED_MISSING.clear();
        }
        if (LOGGED_MISSING.add(key)) {
            LesRaisinsArmor.LOGGER.debug(
                    "Equipment attribute {} is not available on {}; contribution skipped", attribute, type);
        }
    }
}
