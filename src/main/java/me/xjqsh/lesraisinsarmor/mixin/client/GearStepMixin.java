package me.xjqsh.lesraisinsarmor.mixin.client;

import me.xjqsh.lesraisinsarmor.client.GearSteps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class GearStepMixin {
    @Inject(method = "walkingStepSound", at = @At("TAIL"))
    private void lrarmor$gearStep(CallbackInfo info) {
        if ((Object) this instanceof LivingEntity living) {
            GearSteps.play(living);
        }
    }
}
