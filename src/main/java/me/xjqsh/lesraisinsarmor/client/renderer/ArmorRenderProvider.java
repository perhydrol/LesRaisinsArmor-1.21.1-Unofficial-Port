package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.data.SuitId;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

import java.util.Objects;

/**
 * One lazily created renderer per armor item. The renderer is rebuilt when the visual suit from the
 * synchronized data map changes; the provider never binds the first queried suit to the item.
 */
public final class ArmorRenderProvider implements GeoRenderProvider {
    private final LrArmorItem item;
    private String suit;
    private BedrockArmorRenderer renderer;

    public ArmorRenderProvider(LrArmorItem item) {
        this.item = item;
    }

    @Override
    public @Nullable <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(
            @Nullable T livingEntity, ItemStack itemStack, @Nullable EquipmentSlot equipmentSlot,
            @Nullable HumanoidModel<T> original) {
        String currentSuit = this.item.getSuitIdf();
        if (this.renderer == null || !Objects.equals(currentSuit, this.suit)) {
            long start = RenderProfiler.begin(ProfileSession.Probe.RENDERER_CREATE);
            try {
                ResourceLocation suitId = SuitId.tryParse(currentSuit);
                if (suitId == null) {
                    suitId = SuitId.parse(this.item.getDefaultSuitIdf());
                }
                this.renderer = new BedrockArmorRenderer(
                        suitId.withPath("armor/" + suitId.getPath()));
                this.suit = currentSuit;
                RenderProfiler.recordRendererCreation();
            } finally {
                RenderProfiler.end(ProfileSession.Probe.RENDERER_CREATE, start);
            }
        }
        return this.renderer;
    }
}
