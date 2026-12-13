package me.xjqsh.lesraisinsarmor.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class BedrockArmorRenderer extends GeoArmorRenderer<LrArmorItem> {
    public BedrockArmorRenderer(ResourceLocation assetBase) {
        super(new LrArmorGeoModel(assetBase));
    }

    @Override
    public void actuallyRender(PoseStack poseStack, LrArmorItem animatable, BakedGeoModel model,
            @Nullable RenderType renderType, MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight,
            int packedOverlay, int colour) {
        long start = RenderProfiler.begin(ProfileSession.Probe.ARMOR_DRAW);
        try {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                    isReRender, partialTick, packedLight, packedOverlay, colour);
        } finally {
            RenderProfiler.end(ProfileSession.Probe.ARMOR_DRAW, start);
        }
    }
}
