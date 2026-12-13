package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class BedrockArmorRenderer extends GeoArmorRenderer<LrArmorItem> {
    private static final ResourceLocation ANIMATION_LOCATION = ResourceLocation.fromNamespaceAndPath(
            LesRaisinsArmor.MOD_ID, "animations/item/armor/default.animation.json");

    public BedrockArmorRenderer(String suit) {
        super(new DefaultedItemGeoModel<>(ResourceLocation.fromNamespaceAndPath(
                LesRaisinsArmor.MOD_ID, "armor/" + suit)) {
            @Override
            public ResourceLocation getAnimationResource(LrArmorItem animatable) {
                return ANIMATION_LOCATION;
            }
        });
    }
}
