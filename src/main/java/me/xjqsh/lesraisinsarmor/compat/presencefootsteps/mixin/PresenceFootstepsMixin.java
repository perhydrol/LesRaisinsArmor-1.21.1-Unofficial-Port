package me.xjqsh.lesraisinsarmor.compat.presencefootsteps.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import me.xjqsh.lesraisinsarmor.effect.StepSilenceRules;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "eu.ha3.presencefootsteps.sound.generator.TerrestrialStepSoundGenerator", remap = false)
public abstract class PresenceFootstepsMixin {
    @Shadow
    @Final
    protected LivingEntity entity;

    // Jump and landing share playStep, so guard only calls made by ground movement.
    @WrapWithCondition(
            method = {
                    "simulateFootsteps()V",
                    "produceStep(Leu/ha3/presencefootsteps/sound/State;D)V",
                    "simulateBrushes()V"
            },
            at = @At(value = "INVOKE",
                    target = "Leu/ha3/presencefootsteps/sound/generator/TerrestrialStepSoundGenerator;"
                            + "playStep(Leu/ha3/presencefootsteps/world/Association;"
                            + "Leu/ha3/presencefootsteps/sound/State;)V"),
            remap = false, require = 0, expect = 4)
    private boolean lrarmor$allowGroundStep(@Coerce Object generator, @Coerce Object association,
            @Coerce Object state) {
        return entity.isInWater() || !StepSilenceRules.shouldSilence(entity);
    }
}
