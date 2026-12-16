package me.xjqsh.lesraisinsarmor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.xjqsh.lesraisinsarmor.runtime.StepSilenceRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Suppresses only the walking step sound and the STEP vibration inside
 * {@code Entity.vibrationAndSoundEffectsFromBlock}. The method's return value, step-distance
 * progression, landing, swimming, attacks and all other game events are untouched.
 */
@Mixin(Entity.class)
public abstract class EntityStepSoundMixin {
    @WrapOperation(method = "vibrationAndSoundEffectsFromBlock",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;walkingStepSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void lrarmor$walkingStepSound(Entity entity, BlockPos pos, BlockState state,
            Operation<Void> original) {
        if (!StepSilenceRules.shouldSilence(entity)) {
            original.call(entity, pos, state);
        }
    }

    @WrapOperation(method = "vibrationAndSoundEffectsFromBlock",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V"))
    private void lrarmor$stepGameEvent(Level level, Holder<GameEvent> gameEvent, Vec3 position,
            GameEvent.Context context, Operation<Void> original) {
        if (!StepSilenceRules.shouldSilence((Entity) (Object) this)) {
            original.call(level, gameEvent, position, context);
        }
    }
}
