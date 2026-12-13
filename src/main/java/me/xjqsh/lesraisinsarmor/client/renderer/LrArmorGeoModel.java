package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

/**
 * One item-level armor model. The model path follows the visual suit, while the animation path is
 * shared by the armor family. The static short-circuit never mutates GeckoLib classes and never
 * shares animation instance IDs.
 */
public final class LrArmorGeoModel extends DefaultedItemGeoModel<LrArmorItem> {
    /**
     * @param assetBase namespace and {@code armor/<path>} suffix resolved from the visual suit
     */
    public LrArmorGeoModel(ResourceLocation assetBase) {
        super(assetBase);
    }

    @Override
    public ResourceLocation getAnimationResource(LrArmorItem animatable) {
        return ArmorAnimationState.ANIMATION_LOCATION;
    }

    @Override
    public void handleAnimations(LrArmorItem animatable, long instanceId,
            AnimationState<LrArmorItem> animationState, float partialTick) {
        if (ArmorRenderMode.current() == ArmorRenderMode.STATIC
                && ArmorAnimationState.isStaticSafe()) {
            RenderProfiler.recordAnimationSkipped();
            return;
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.ANIMATION);
        try {
            super.handleAnimations(animatable, instanceId, animationState, partialTick);
        } finally {
            RenderProfiler.end(ProfileSession.Probe.ANIMATION, start);
        }
    }
}
