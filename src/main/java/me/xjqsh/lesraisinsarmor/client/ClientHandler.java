package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.resource.ArmorRenderConfigManager;
import me.xjqsh.lesraisinsarmor.client.resource.data.ArmorPartRenderConfig;
import me.xjqsh.lesraisinsarmor.client.resource.data.ArmorRenderConfig;
import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public class ClientHandler {
    private static final Map<LivingEntity, Deque<List<VisibilityChange>>> PENDING_RESTORES = new WeakHashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderEntity(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity living = event.getEntity();
        restorePending(living);
        if (event.isCanceled()) return;

        EntityModel<?> model = event.getRenderer().getModel();
        List<VisibilityChange> changes = new ArrayList<>();
        if (model instanceof PlayerModel<?> playerModel) {
            resolveVisibleParts(living, EquipmentSlot.HEAD, playerModel, changes);
            resolveVisibleParts(living, EquipmentSlot.CHEST, playerModel, changes);
            resolveVisibleParts(living, EquipmentSlot.LEGS, playerModel, changes);
            resolveVisibleParts(living, EquipmentSlot.FEET, playerModel, changes);
        } else if (model instanceof HumanoidModel<?> humanoidModel) {
            resolveVisibleParts(living, EquipmentSlot.HEAD, humanoidModel, changes);
            resolveVisibleParts(living, EquipmentSlot.CHEST, humanoidModel, changes);
            resolveVisibleParts(living, EquipmentSlot.LEGS, humanoidModel, changes);
            resolveVisibleParts(living, EquipmentSlot.FEET, humanoidModel, changes);
        }

        if (!changes.isEmpty()) {
            PENDING_RESTORES.computeIfAbsent(living, key -> new ArrayDeque<>()).push(changes);
        }
    }

    @SubscribeEvent
    public static void onRenderEntity(RenderLivingEvent.Post<?, ?> event) {
        Deque<List<VisibilityChange>> pending = PENDING_RESTORES.get(event.getEntity());
        if (pending == null || pending.isEmpty()) return;

        restore(pending.pop());
        if (pending.isEmpty()) {
            PENDING_RESTORES.remove(event.getEntity());
        }
    }

    private static void restorePending(LivingEntity entity) {
        Deque<List<VisibilityChange>> pending = PENDING_RESTORES.remove(entity);
        if (pending == null) return;
        while (!pending.isEmpty()) {
            restore(pending.pop());
        }
    }

    private static void restore(List<VisibilityChange> changes) {
        for (int i = changes.size() - 1; i >= 0; i--) {
            VisibilityChange change = changes.get(i);
            change.part().visible = change.visible();
        }
    }

    private static void resolveVisibleParts(LivingEntity living, EquipmentSlot slot, HumanoidModel<?> model,
            List<VisibilityChange> changes) {
        Item item = living.getItemBySlot(slot).getItem();
        if (item instanceof LrArmorItem lrArmor) {
            ArmorRenderConfig config = getConfig(lrArmor);
            if (config == null) return;
            switch (slot) {
                case HEAD -> setVisibility(config.helmet, model, changes);
                case CHEST -> setVisibility(config.chestplate, model, changes);
                case LEGS -> setVisibility(config.leggings, model, changes);
                case FEET -> setVisibility(config.boots, model, changes);
            }
        }
    }

    private static void setVisibility(ArmorPartRenderConfig config, HumanoidModel<?> model,
            List<VisibilityChange> changes) {
        if (config == null || config.hideParts == null) return;
        for (PlayerModelPart part : config.hideParts) {
            ModelPart modelPart = getModelPart(part, model);
            if (modelPart != null && modelPart.visible) {
                changes.add(new VisibilityChange(modelPart, true));
                modelPart.visible = false;
            }
        }
    }

    private static ModelPart getModelPart(PlayerModelPart part, HumanoidModel<?> model) {
        if (model instanceof PlayerModel<?> playerModel) {
            switch (part) {
                case JACKET:
                    return playerModel.jacket;
                case RIGHT_SLEEVE:
                    return playerModel.rightSleeve;
                case LEFT_SLEEVE:
                    return playerModel.leftSleeve;
                case RIGHT_PANTS:
                    return playerModel.rightPants;
                case LEFT_PANTS:
                    return playerModel.leftPants;
                default:
                    break;
            }
        }
        return switch (part) {
            case HEAD -> model.head;
            case HAT -> model.hat;
            case BODY -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            case LEFT_LEG -> model.leftLeg;
            default -> null;
        };
    }

    private static ArmorRenderConfig getConfig(LrArmorItem lrArmor) {
        return ArmorRenderConfigManager.getInstance().getConfig(ResourceLocation.tryBuild(LesRaisinsArmor.MOD_ID, lrArmor.getSuitIdf()));
    }

    private record VisibilityChange(ModelPart part, boolean visible) {
    }
}
