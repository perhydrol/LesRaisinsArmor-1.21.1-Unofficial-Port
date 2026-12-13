package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.client.resource.ArmorRenderConfigManager;
import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * Shared visibility rule for normal rendering and Epic Fight. Resolution reads only the four armor
 * slots and a precompiled bit mask; the normal path applies it only around the base model draw and
 * restores exactly the parts it hid.
 */
public final class PlayerPartVisibility {
    private static final EquipmentSlot[] ARMOR_SLOTS = { EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private static final int HEAD = PlayerModelPart.HEAD.bit();
    private static final int HAT = PlayerModelPart.HAT.bit();
    private static final int BODY = PlayerModelPart.BODY.bit();
    private static final int JACKET = PlayerModelPart.JACKET.bit();
    private static final int RIGHT_ARM = PlayerModelPart.RIGHT_ARM.bit();
    private static final int RIGHT_SLEEVE = PlayerModelPart.RIGHT_SLEEVE.bit();
    private static final int LEFT_ARM = PlayerModelPart.LEFT_ARM.bit();
    private static final int LEFT_SLEEVE = PlayerModelPart.LEFT_SLEEVE.bit();
    private static final int RIGHT_LEG = PlayerModelPart.RIGHT_LEG.bit();
    private static final int RIGHT_PANTS = PlayerModelPart.RIGHT_PANTS.bit();
    private static final int LEFT_LEG = PlayerModelPart.LEFT_LEG.bit();
    private static final int LEFT_PANTS = PlayerModelPart.LEFT_PANTS.bit();

    private PlayerPartVisibility() {
    }

    public static int resolveMask(LivingEntity entity) {
        int mask = 0;
        ArmorRenderConfigManager manager = ArmorRenderConfigManager.getInstance();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            Item item = entity.getItemBySlot(slot).getItem();
            if (!(item instanceof LrArmorItem armor)) {
                continue;
            }
            if (RenderProfiler.isColdActive()) {
                RenderProfiler.markFirstSeen(item, BuiltInRegistries.ITEM.getKey(item).toString());
            }
            ArmorRenderConfigManager.Visibility visibility = manager
                    .getVisibility(armor.getSuitIdf());
            if (visibility != null) {
                mask |= visibility.maskFor(slot);
            }
        }
        return mask;
    }

    /**
     * Hides only parts that are currently visible.
     *
     * @return the bit mask that was actually changed, to be passed to {@link #restore}
     */
    public static int hide(HumanoidModel<?> model, int mask) {
        if (mask == 0) {
            return 0;
        }
        int applied = 0;
        if ((mask & HEAD) != 0 && model.head.visible) {
            model.head.visible = false;
            applied |= HEAD;
        }
        if ((mask & HAT) != 0 && model.hat.visible) {
            model.hat.visible = false;
            applied |= HAT;
        }
        if ((mask & BODY) != 0 && model.body.visible) {
            model.body.visible = false;
            applied |= BODY;
        }
        if ((mask & RIGHT_ARM) != 0 && model.rightArm.visible) {
            model.rightArm.visible = false;
            applied |= RIGHT_ARM;
        }
        if ((mask & LEFT_ARM) != 0 && model.leftArm.visible) {
            model.leftArm.visible = false;
            applied |= LEFT_ARM;
        }
        if ((mask & RIGHT_LEG) != 0 && model.rightLeg.visible) {
            model.rightLeg.visible = false;
            applied |= RIGHT_LEG;
        }
        if ((mask & LEFT_LEG) != 0 && model.leftLeg.visible) {
            model.leftLeg.visible = false;
            applied |= LEFT_LEG;
        }
        if (model instanceof PlayerModel<?> player) {
            if ((mask & JACKET) != 0 && player.jacket.visible) {
                player.jacket.visible = false;
                applied |= JACKET;
            }
            if ((mask & RIGHT_SLEEVE) != 0 && player.rightSleeve.visible) {
                player.rightSleeve.visible = false;
                applied |= RIGHT_SLEEVE;
            }
            if ((mask & LEFT_SLEEVE) != 0 && player.leftSleeve.visible) {
                player.leftSleeve.visible = false;
                applied |= LEFT_SLEEVE;
            }
            if ((mask & RIGHT_PANTS) != 0 && player.rightPants.visible) {
                player.rightPants.visible = false;
                applied |= RIGHT_PANTS;
            }
            if ((mask & LEFT_PANTS) != 0 && player.leftPants.visible) {
                player.leftPants.visible = false;
                applied |= LEFT_PANTS;
            }
        }
        return applied;
    }

    public static void restore(HumanoidModel<?> model, int applied) {
        if (applied == 0) {
            return;
        }
        if ((applied & HEAD) != 0) {
            model.head.visible = true;
        }
        if ((applied & HAT) != 0) {
            model.hat.visible = true;
        }
        if ((applied & BODY) != 0) {
            model.body.visible = true;
        }
        if ((applied & RIGHT_ARM) != 0) {
            model.rightArm.visible = true;
        }
        if ((applied & LEFT_ARM) != 0) {
            model.leftArm.visible = true;
        }
        if ((applied & RIGHT_LEG) != 0) {
            model.rightLeg.visible = true;
        }
        if ((applied & LEFT_LEG) != 0) {
            model.leftLeg.visible = true;
        }
        if (model instanceof PlayerModel<?> player) {
            if ((applied & JACKET) != 0) {
                player.jacket.visible = true;
            }
            if ((applied & RIGHT_SLEEVE) != 0) {
                player.rightSleeve.visible = true;
            }
            if ((applied & LEFT_SLEEVE) != 0) {
                player.leftSleeve.visible = true;
            }
            if ((applied & RIGHT_PANTS) != 0) {
                player.rightPants.visible = true;
            }
            if ((applied & LEFT_PANTS) != 0) {
                player.leftPants.visible = true;
            }
        }
    }
}
