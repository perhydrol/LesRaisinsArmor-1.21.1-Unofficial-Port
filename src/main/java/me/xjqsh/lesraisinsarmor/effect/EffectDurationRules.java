package me.xjqsh.lesraisinsarmor.effect;

import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import me.xjqsh.lesraisinsarmor.mixin.MobEffectInstanceDurationAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Scales the duration of a newly applied, finite mob effect once. The instance is mutated in place
 * so amplifier, source, particles, icon visibility, cures and the hidden effect chain are kept.
 * Infinite effects and zero-duration effects are never scaled, and refeeding the same instance
 * cannot compound the multiplier.
 *
 * <p>Tracking uses identity rather than equals/hashCode because a mob-effect instance's hash
 * includes its mutable duration. The bounded identity set avoids retaining effect instances for
 * the lifetime of the process while keeping the one-shot guarantee for ordinary applications.</p>
 */
public final class EffectDurationRules {
    private static final int MAX_TRACKED_INSTANCES = 4096;
    private static final Set<MobEffectInstance> SCALED =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private EffectDurationRules() {
    }

    public static MobEffectInstance apply(LivingEntity entity, MobEffectInstance instance) {
        if (instance == null || entity.level().isClientSide() || instance.isInfiniteDuration()
                || instance.getDuration() <= 0 || !WearerTags.isWearer(entity)) {
            return instance;
        }
        ResourceLocation effectId = instance.getEffect().unwrapKey()
                .map(key -> key.location()).orElse(null);
        if (effectId == null) {
            return instance;
        }
        double multiplier = 1.0D;
        for (EffectContribution contribution : EquipmentService.resolve(entity).contributions()) {
            if (contribution.effect() instanceof ResolvedEffect.EffectDuration duration
                    && duration.effects().contains(effectId)) {
                multiplier *= duration.multiplier();
            }
        }
        if (multiplier == 1.0D) {
            return instance;
        }
        if (SCALED.size() >= MAX_TRACKED_INSTANCES) {
            SCALED.clear();
        }
        if (!SCALED.add(instance)) {
            return instance;
        }
        long scaled = Math.round(instance.getDuration() * multiplier);
        int duration = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, scaled));
        ((MobEffectInstanceDurationAccessor) instance).lrarmor$setDuration(duration);
        return instance;
    }
}
