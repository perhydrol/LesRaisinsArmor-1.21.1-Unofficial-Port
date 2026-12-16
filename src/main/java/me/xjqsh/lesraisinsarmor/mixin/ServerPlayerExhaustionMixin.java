package me.xjqsh.lesraisinsarmor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.xjqsh.lesraisinsarmor.runtime.ExhaustionRules;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Wraps only the movement-statistics exhaustion calls. Food, regeneration and other mods' calls
 * are not modified. The sprint decision is made at the original call site, not by a global flag.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerExhaustionMixin {
    @WrapOperation(method = "checkMovementStatistics",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;causeFoodExhaustion(F)V"))
    private void lrarmor$scaleMovementExhaustion(ServerPlayer player, float amount, Operation<Void> original) {
        original.call(player, ExhaustionRules.scale(player, amount));
    }
}
