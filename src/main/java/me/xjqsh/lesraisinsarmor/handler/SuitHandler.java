package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.init.ModEffects;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public class SuitHandler {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!CommonConfig.enableArmorSetEffect.get()) {
            return;
        }
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 10 != 0) {
            return;
        }

        Item item = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (item instanceof LrArmorItem armorItem && armorItem.getSuitCount(player) == 4) {
            if ("medical".equals(armorItem.getSuitIdf())) {
                if (player.getEffect(ModEffects.RESCUE_COOLDOWN) == null) {
                    armorItem.applyEffect(player);
                }
            } else {
                armorItem.applyEffect(player);
            }
        }
    }

    /**
     * Heavy armor reduces only the part of the final damage that is not consumed by absorption.
     * The old Forge event ran after absorption; this keeps both the absorbed and unabsorbed
     * portions consistent with that behavior.
     */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()
                || !event.getEntity().hasEffect(ModEffects.HEAVY_ARMOR)) {
            return;
        }
        float damage = event.getNewDamage();
        float absorbed = Math.min(event.getEntity().getAbsorptionAmount(), damage);
        event.setNewDamage(absorbed + (damage - absorbed) * 0.85F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        // The old Forge LivingHurtEvent ran before armor reduction but after shield handling.
        // LivingIncomingDamageEvent is earlier, so a blocked hit can still reach this threshold.
        // This is the documented semantic change from the migration review.
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.getHealth() - event.getAmount() < player.getMaxHealth() * 0.3F
                && player.hasEffect(ModEffects.RESCUE)) {
            player.removeEffect(ModEffects.RESCUE);
            player.addEffect(new MobEffectInstance(ModEffects.RESCUE_COOLDOWN, 600));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 3));
        }
    }
}
