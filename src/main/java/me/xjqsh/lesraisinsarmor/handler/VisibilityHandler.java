package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.runtime.VisibilityTracker;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Multiplies the vanilla visibility percentage through the event's documented multiplicative
 * semantics. It does not grant invisibility, hide models or clear aggro. The event path only reads
 * the precomputed ability cache and the stillness tracker.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class VisibilityHandler {
    private VisibilityHandler() {
    }

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity entity = event.getEntity();
        if (!WearerTags.isWearer(entity)) {
            return;
        }
        WearerAbilities abilities = AbilityCache.get(entity);
        if (!abilities.hasConditionalVisibility()) {
            return;
        }
        long now = entity.level().getGameTime();
        boolean still = abilities.visibilityStillTicks() > 0
                && VisibilityTracker.stillTicks(entity) >= abilities.visibilityStillTicks();
        double multiplier = abilities.visibility(now, EffectStateService.exposureUntil(entity),
                still, entity.isCrouching());
        if (Double.isFinite(multiplier) && multiplier >= 0.0D && multiplier != 1.0D) {
            event.modifyVisibility(multiplier);
        }
    }
}
