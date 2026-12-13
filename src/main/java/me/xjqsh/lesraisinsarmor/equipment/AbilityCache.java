package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Per-entity derived ability cache. Server refresh and client prediction both resolve through the
 * same pure rules. A cheap equipment-component fingerprint invalidates the entry immediately when
 * a piece, plugin or exposure state changes; a 10-tick TTL bounds the cost of deadline expiry.
 */
public final class AbilityCache {
    private static final int TTL_TICKS = 10;
    private static final Map<LivingEntity, Entry> CACHE = new WeakHashMap<>();

    private AbilityCache() {
    }

    public static WearerAbilities get(LivingEntity entity) {
        if (!WearerTags.isWearer(entity)) {
            CACHE.remove(entity);
            return WearerAbilities.NONE;
        }
        long now = entity.level().getGameTime();
        int fingerprint = fingerprint(entity);
        Entry entry = CACHE.get(entity);
        if (entry != null && entry.equipmentFingerprint == fingerprint && now - entry.gameTime < TTL_TICKS) {
            return entry.abilities;
        }
        if (!hasModArmor(entity)) {
            CACHE.remove(entity);
            return WearerAbilities.NONE;
        }
        EquipmentSnapshot snapshot = EquipmentService.snapshot(entity);
        EffectResolver.Resolution resolution = EffectResolver.resolve(
                snapshot, EffectResolver.Options.current());
        WearerAbilities abilities = derive(resolution.contributions());
        CACHE.put(entity, new Entry(now, fingerprint, abilities));
        return abilities;
    }

    public static WearerAbilities derive(List<EffectContribution> contributions) {
        ResolvedEffect.StepSilence.Mode stepSilence = null;
        boolean stepSilenceSuit = false;
        double visibility = 1.0D;
        double visibilitySuit = 1.0D;
        int stillTicks = 0;
        double stillVisibility = 1.0D;
        double stillVisibilitySuit = 1.0D;
        int exposureTicks = 0;
        boolean exposeOnAttack = false;
        boolean exposeOnHurt = false;
        ResolvedEffect.Scan scan = null;
        double exhaustionGeneral = 1.0D;
        double exhaustionSprint = 1.0D;

        for (EffectContribution contribution : contributions) {
            ResolvedEffect effect = contribution.effect();
            if (effect instanceof ResolvedEffect.StepSilence silence) {
                if (stepSilence != ResolvedEffect.StepSilence.Mode.WALK_AND_SNEAK) {
                    stepSilence = silence.mode();
                }
                stepSilenceSuit |= contribution.source().sourceKind() == EffectSource.SourceKind.SUIT;
            } else if (effect instanceof ResolvedEffect.Visibility value) {
                visibility *= value.multiplier();
                stillVisibility *= value.stillMultiplier();
                if (value.stillTicks() > 0) {
                    stillTicks = Math.max(stillTicks, value.stillTicks());
                }
                if (contribution.source().sourceKind() == EffectSource.SourceKind.SUIT) {
                    visibilitySuit *= value.multiplier();
                    stillVisibilitySuit *= value.stillMultiplier();
                }
            } else if (effect instanceof ResolvedEffect.Exposure exposure) {
                exposureTicks = Math.max(exposureTicks, exposure.ticks());
                exposeOnAttack |= exposure.onAttack();
                exposeOnHurt |= exposure.onHurt();
            } else if (effect instanceof ResolvedEffect.Scan value) {
                if (scan == null || value.radius() > scan.radius()) {
                    scan = value;
                }
            } else if (effect instanceof ResolvedEffect.Exhaustion value) {
                exhaustionGeneral *= value.generalMultiplier();
                exhaustionSprint *= value.sprintMultiplier();
            }
        }

        double visibilityExposed = visibilitySuit == 0.0D ? visibility : visibility / visibilitySuit;
        double stillExposed = stillVisibilitySuit == 0.0D ? stillVisibility : stillVisibility / stillVisibilitySuit;
        return new WearerAbilities(stepSilence, stepSilenceSuit,
                visibility, visibilityExposed, stillTicks, stillVisibility, stillExposed,
                exposureTicks, exposeOnAttack, exposeOnHurt, scan,
                exhaustionGeneral, exhaustionSprint);
    }

    public static void clear(LivingEntity entity) {
        CACHE.remove(entity);
    }

    public static void clearAll() {
        CACHE.clear();
    }

    private static int fingerprint(LivingEntity entity) {
        int hash = 1;
        for (ArmorItem.Type type : me.xjqsh.lesraisinsarmor.armor.ArmorSlots.HUMANOID) {
            ItemStack stack = entity.getItemBySlot(type.getSlot());
            hash = 31 * hash + (stack.isEmpty() ? 0 : ItemStack.hashItemAndComponents(stack));
        }
        return hash;
    }

    private static boolean hasModArmor(LivingEntity entity) {
        for (ArmorItem.Type type : me.xjqsh.lesraisinsarmor.armor.ArmorSlots.HUMANOID) {
            ItemStack stack = entity.getItemBySlot(type.getSlot());
            if (!stack.isEmpty() && ArmorDataMaps.armor(stack) != null) {
                return true;
            }
        }
        return false;
    }

    private record Entry(long gameTime, int equipmentFingerprint, WearerAbilities abilities) {
    }
}
