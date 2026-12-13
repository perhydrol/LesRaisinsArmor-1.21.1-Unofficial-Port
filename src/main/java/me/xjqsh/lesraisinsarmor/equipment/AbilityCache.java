package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.init.ModAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Per-entity derived ability cache. Server refresh and client prediction both resolve through the
 * same pure rules. The cache lives in a non-persistent data attachment on the entity instance, so
 * integrated-server and client entities never share entries even when their numeric IDs collide.
 * Equipment changes clear it explicitly; the 10-tick TTL catches component changes made by paths
 * that do not fire an equipment event.
 */
public final class AbilityCache {
    private static final int TTL_TICKS = 10;

    private AbilityCache() {
    }

    public static WearerAbilities get(LivingEntity entity) {
        return entry(entity).abilities();
    }

    public static Entry entry(LivingEntity entity) {
        if (!WearerTags.isWearer(entity)) {
            entity.removeData(ModAttachments.ABILITY_CACHE);
            return Entry.EMPTY;
        }
        long now = entity.level().getGameTime();
        Entry entry = entity.getExistingDataOrNull(ModAttachments.ABILITY_CACHE);
        if (entry != null && entry.gameTime() != Long.MIN_VALUE
                && now >= entry.gameTime() && now - entry.gameTime() < TTL_TICKS) {
            return entry;
        }
        if (!hasModArmor(entity)) {
            entity.removeData(ModAttachments.ABILITY_CACHE);
            return Entry.EMPTY;
        }
        EquipmentSnapshot snapshot = EquipmentService.snapshot(entity);
        EffectResolver.Resolution resolution = EffectResolver.resolve(
                snapshot, EffectResolver.Options.current());
        WearerAbilities abilities = derive(resolution.contributions());
        Entry updated = new Entry(now, abilities, GearVolume.resolve(snapshot, abilities));
        entity.setData(ModAttachments.ABILITY_CACHE, updated);
        return updated;
    }

    public static WearerAbilities derive(List<EffectContribution> contributions) {
        ResolvedEffect.StepSilence.Mode stepSilence = null;
        boolean stepSilenceSuit = false;
        double visibility = 1.0D;
        double visibilityNonSuit = 1.0D;
        int stillTicks = 0;
        double stillVisibility = 1.0D;
        double stillVisibilityNonSuit = 1.0D;
        int exposureTicks = 0;
        boolean exposeOnAttack = false;
        boolean exposeOnHurt = false;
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
                if (contribution.source().sourceKind() != EffectSource.SourceKind.SUIT) {
                    visibilityNonSuit *= value.multiplier();
                    stillVisibilityNonSuit *= value.stillMultiplier();
                }
                if (value.stillTicks() > 0) {
                    stillTicks = Math.max(stillTicks, value.stillTicks());
                }
            } else if (effect instanceof ResolvedEffect.Exposure exposure) {
                exposureTicks = Math.max(exposureTicks, exposure.ticks());
                exposeOnAttack |= exposure.onAttack();
                exposeOnHurt |= exposure.onHurt();
            } else if (effect instanceof ResolvedEffect.Exhaustion value) {
                exhaustionGeneral *= value.generalMultiplier();
                exhaustionSprint *= value.sprintMultiplier();
            }
        }

        ScanAbility scan = ScanAbility.first(contributions);
        return new WearerAbilities(stepSilence, stepSilenceSuit,
                visibility, visibilityNonSuit, stillTicks, stillVisibility, stillVisibilityNonSuit,
                exposureTicks, exposeOnAttack, exposeOnHurt,
                scan == null ? null : scan.effect(),
                exhaustionGeneral, exhaustionSprint);
    }

    public static void clear(LivingEntity entity) {
        entity.removeData(ModAttachments.ABILITY_CACHE);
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

    /**
     * Internal cache payload. It deliberately contains only immutable numbers and enums; the
     * attachment itself provides instance identity and lifetime.
     */
    public record Entry(long gameTime, WearerAbilities abilities, float gearVolume) {
        public static final Entry EMPTY = new Entry(Long.MIN_VALUE, WearerAbilities.NONE, 0);
    }
}
