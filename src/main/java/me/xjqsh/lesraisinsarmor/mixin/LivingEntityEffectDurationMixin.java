package me.xjqsh.lesraisinsarmor.mixin;

import me.xjqsh.lesraisinsarmor.effect.EffectDurationRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * One-time duration scaling before vanilla merging. The event API only exposes an applicability
 * decision, so this narrow hook keeps existing duration/merge semantics.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEffectDurationMixin {
    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), argsOnly = true)
    private MobEffectInstance lrarmor$scaleEffectDuration(MobEffectInstance instance) {
        return EffectDurationRules.apply((LivingEntity) (Object) this, instance);
    }
}
