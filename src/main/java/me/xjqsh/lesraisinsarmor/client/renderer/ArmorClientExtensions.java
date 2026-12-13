package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

/**
 * Lazy GeckoLib armor renderer for one armor item. The renderer is created on first use and
 * reused for every frame.
 */
public final class ArmorClientExtensions implements IClientItemExtensions {
    private final LrArmorItem item;
    private BedrockArmorRenderer renderer;

    public ArmorClientExtensions(LrArmorItem item) {
        this.item = item;
    }

    @Override
    public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
            EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
        if (renderer == null) {
            renderer = new BedrockArmorRenderer(item.getSuitIdf());
        }
        renderer.prepForRender(livingEntity, itemStack, equipmentSlot, original);
        return renderer;
    }
}
