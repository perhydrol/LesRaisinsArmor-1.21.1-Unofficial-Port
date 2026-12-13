package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Explicit, data-driven effect whitelist immunity. Only effect IDs listed by a winning equipment
 * definition are rejected; HARMFUL is never used as a category because Spore registers some
 * harmful effects as neutral. Already active effects are not removed and positive Spore effects
 * such as symbiosis remain allowed.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class MobEffectHandler {
    private MobEffectHandler() {
    }

    @SubscribeEvent
    public static void onApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !WearerTags.isWearer(entity)) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        ResourceLocation effectId = instance.getEffect().unwrapKey()
                .map(key -> key.location()).orElse(null);
        if (effectId == null) {
            return;
        }
        for (EffectContribution contribution : EquipmentService.resolve(entity).contributions()) {
            if (contribution.effect() instanceof ResolvedEffect.EffectImmunity immunity
                    && immunity.effects().contains(effectId)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                return;
            }
        }
    }
}
