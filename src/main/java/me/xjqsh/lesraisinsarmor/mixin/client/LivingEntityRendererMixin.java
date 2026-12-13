package me.xjqsh.lesraisinsarmor.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.client.renderer.PlayerPartVisibility;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies body-part hiding only around the base model draw. Render layers, including third-party
 * armor, curios and backpack layers, keep seeing the original visibility.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private static void lrarmor$renderWithHiddenParts(EntityModel<?> model, PoseStack poseStack,
            VertexConsumer buffer, int packedLight, int packedOverlay, int colour,
            Operation<Void> original, LivingEntity entity, float entityYaw, float partialTicks,
            PoseStack outerPoseStack, MultiBufferSource outerBuffer, int outerPackedLight) {
        if (!(model instanceof HumanoidModel<?> humanoid)) {
            original.call(model, poseStack, buffer, packedLight, packedOverlay, colour);
            return;
        }

        boolean profiled = RenderProfiler.isActive();
        long resolveStart = profiled
                ? RenderProfiler.begin(ProfileSession.Probe.VISIBILITY_RESOLVE_NORMAL)
                : 0L;
        int mask = PlayerPartVisibility.resolveMask(entity);
        if (profiled) {
            RenderProfiler.end(ProfileSession.Probe.VISIBILITY_RESOLVE_NORMAL, resolveStart);
            RenderProfiler.recordVisibility(ProfileSession.Path.NORMAL, mask);
        }

        if (mask == 0) {
            original.call(model, poseStack, buffer, packedLight, packedOverlay, colour);
            return;
        }

        int applied = 0;
        try {
            long applyStart = profiled
                    ? RenderProfiler.begin(ProfileSession.Probe.VISIBILITY_APPLY)
                    : 0L;
            try {
                applied = PlayerPartVisibility.hide(humanoid, mask);
            } finally {
                if (profiled) {
                    RenderProfiler.end(ProfileSession.Probe.VISIBILITY_APPLY, applyStart);
                }
            }

            original.call(model, poseStack, buffer, packedLight, packedOverlay, colour);
        } finally {
            long restoreStart = profiled
                    ? RenderProfiler.begin(ProfileSession.Probe.VISIBILITY_RESTORE)
                    : 0L;
            PlayerPartVisibility.restore(humanoid, applied);
            if (profiled) {
                RenderProfiler.end(ProfileSession.Probe.VISIBILITY_RESTORE, restoreStart);
            }
        }
    }
}
