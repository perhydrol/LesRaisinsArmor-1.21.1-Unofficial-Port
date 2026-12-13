package me.xjqsh.lesraisinsarmor.compat.epicfight;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.client.renderer.PlayerPartVisibility;
import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.render.PrepareModelEvent;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;
import yesman.epicfight.client.renderer.patched.entity.PresetRenderer;

/**
 * Optional Epic Fight integration. This class is only loaded by client setup when Epic Fight is
 * present, so its types never enter a dedicated server class path.
 * <p>
 * The callback reuses Epic Fight's native PREPARE_MODEL_TO_RENDER hook and its own HumanoidMesh. It
 * only hides parts listed by the shared visibility rule and never forces parts visible.
 */
@OnlyIn(Dist.CLIENT)
public final class EpicFightClientCompat {
    private static boolean registered;
    private static boolean disabled;

    private EpicFightClientCompat() {
    }

    public static void init() {
        if (registered) {
            return;
        }
        registered = true;
        EpicFightClientEventHooks.Render.PREPARE_MODEL_TO_RENDER
                .registerEvent(EpicFightClientCompat::onPrepareModel);
    }

    private static void onPrepareModel(PrepareModelEvent event) {
        if (disabled) {
            return;
        }
        RenderProfiler.recordEfPrepare();
        long callbackStart = RenderProfiler.begin(ProfileSession.Probe.EF_PREPARE);
        try {
            // Only paths that call mesh.initialize() before posting the event may be modified.
            // PCustomEntityRenderer posts the event without initialization and has no layers.
            if (!(event.getRenderer() instanceof PatchedLivingEntityRenderer<?, ?, ?, ?, ?>)
                    && !(event.getRenderer() instanceof PresetRenderer)) {
                return;
            }
            if (!(event.getMesh() instanceof HumanoidMesh mesh)) {
                return;
            }
            LivingEntity entity = event.getEntityPatch().getOriginal();
            if (entity == null) {
                return;
            }
            long resolveStart = RenderProfiler
                    .begin(ProfileSession.Probe.VISIBILITY_RESOLVE_EPICFIGHT);
            int mask = PlayerPartVisibility.resolveMask(entity);
            RenderProfiler.end(ProfileSession.Probe.VISIBILITY_RESOLVE_EPICFIGHT, resolveStart);
            RenderProfiler.recordVisibility(ProfileSession.Path.EPICFIGHT, mask);
            if (mask == 0) {
                return;
            }
            long applyStart = RenderProfiler.begin(ProfileSession.Probe.VISIBILITY_APPLY);
            try {
                hide(mesh, mask);
            } finally {
                RenderProfiler.end(ProfileSession.Probe.VISIBILITY_APPLY, applyStart);
            }
        } catch (RuntimeException | LinkageError error) {
            disabled = true;
            LesRaisinsArmor.LOGGER.warn(
                    "Disabling Epic Fight armor visibility compatibility after an unexpected error",
                    error);
        } finally {
            RenderProfiler.end(ProfileSession.Probe.EF_PREPARE, callbackStart);
        }
    }

    private static void hide(HumanoidMesh mesh, int mask) {
        if ((mask & PlayerModelPart.HEAD.bit()) != 0 && mesh.head != null) {
            mesh.head.setHidden(true);
        }
        if ((mask & PlayerModelPart.HAT.bit()) != 0 && mesh.hat != null) {
            mesh.hat.setHidden(true);
        }
        if ((mask & PlayerModelPart.BODY.bit()) != 0 && mesh.torso != null) {
            mesh.torso.setHidden(true);
        }
        if ((mask & PlayerModelPart.JACKET.bit()) != 0 && mesh.jacket != null) {
            mesh.jacket.setHidden(true);
        }
        if ((mask & PlayerModelPart.RIGHT_ARM.bit()) != 0 && mesh.rightArm != null) {
            mesh.rightArm.setHidden(true);
        }
        if ((mask & PlayerModelPart.RIGHT_SLEEVE.bit()) != 0 && mesh.rightSleeve != null) {
            mesh.rightSleeve.setHidden(true);
        }
        if ((mask & PlayerModelPart.LEFT_ARM.bit()) != 0 && mesh.leftArm != null) {
            mesh.leftArm.setHidden(true);
        }
        if ((mask & PlayerModelPart.LEFT_SLEEVE.bit()) != 0 && mesh.leftSleeve != null) {
            mesh.leftSleeve.setHidden(true);
        }
        if ((mask & PlayerModelPart.RIGHT_LEG.bit()) != 0 && mesh.rightLeg != null) {
            mesh.rightLeg.setHidden(true);
        }
        if ((mask & PlayerModelPart.RIGHT_PANTS.bit()) != 0 && mesh.rightPants != null) {
            mesh.rightPants.setHidden(true);
        }
        if ((mask & PlayerModelPart.LEFT_LEG.bit()) != 0 && mesh.leftLeg != null) {
            mesh.leftLeg.setHidden(true);
        }
        if ((mask & PlayerModelPart.LEFT_PANTS.bit()) != 0 && mesh.leftPants != null) {
            mesh.leftPants.setHidden(true);
        }
    }
}
