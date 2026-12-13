package me.xjqsh.lesraisinsarmor.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import me.xjqsh.lesraisinsarmor.client.renderer.BedrockArmorRenderer;
import me.xjqsh.lesraisinsarmor.client.renderer.SleeveTexture;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void lrarmor$renderArm(PoseStack pose, MultiBufferSource buffers, int light,
            AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof LrArmorItem item)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) (Object) this).getModel();
        if (GeoRenderProvider.of(stack).getGeoArmorRenderer(player, stack, EquipmentSlot.CHEST, model)
                instanceof BedrockArmorRenderer renderer) {
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            ResourceLocation texture = SleeveTexture.resolve(renderer, item, slim);
            boolean visible = sleeve.visible;
            try {
                sleeve.visible = true;
                sleeve.render(pose, buffers.getBuffer(RenderType.entityTranslucent(texture)),
                        light, OverlayTexture.NO_OVERLAY);
            } finally {
                sleeve.visible = visible;
            }
        }
    }
}
