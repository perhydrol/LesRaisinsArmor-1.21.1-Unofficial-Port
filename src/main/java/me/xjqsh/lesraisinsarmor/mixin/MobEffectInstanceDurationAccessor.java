package me.xjqsh.lesraisinsarmor.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Minimal write access for one-time duration scaling of a newly added effect instance. */
@Mixin(MobEffectInstance.class)
public interface MobEffectInstanceDurationAccessor {
    @Accessor("duration")
    void lrarmor$setDuration(int duration);
}
