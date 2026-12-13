package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageEffectEngine;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NeoForge damage adapter. It is the only class that touches DamageContainer or mutable damage
 * events. Every effect type receives an immutable value snapshot and returns pure results; this
 * adapter merges those results and writes the damage value at most once per stage.
 *
 * <p>Stage choice follows 1.21.1 {@code LivingEntity.hurt}/{@code actuallyHurt}: incoming fires
 * before shield blocking and armor; Pre fires after armor/enchantment/mob-effect reductions and
 * before absorption is captured. Heavy reduction therefore splits absorption from the unabsorbed
 * portion exactly like the old implementation.</p>
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class DamageEventHandler {
    private DamageEventHandler() {
    }

    /**
     * Rescue eligibility must be evaluated against the values at the start of this listener,
     * before any healing changes later sources' eligibility. The priority keeps the old semantics
     * of running after earlier incoming-damage handlers.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DamageEffectEngine.IncomingContext context = new DamageEffectEngine.IncomingContext(
                event.getAmount(), player.getHealth(), player.getMaxHealth(), profile(event.getSource()));
        List<EffectContribution> contributions = EquipmentService.resolve(player).contributions();
        List<DamageEffectEngine.RescueTrigger> candidates = DamageEffectEngine.rescueCandidates(context,
                contributions);
        if (candidates.isEmpty()) {
            return;
        }

        List<DamageEffectEngine.RescueTrigger> triggered = new ArrayList<>();
        for (DamageEffectEngine.RescueTrigger trigger : candidates) {
            if (EffectStateService.isOnCooldown(player, trigger.contribution().source())) {
                continue;
            }
            if (!EffectStateService.setCooldown(player, trigger.contribution().source(),
                    trigger.effect().cooldownTicks())) {
                continue;
            }
            triggered.add(trigger);
        }
        DamageEffectEngine.RescueRegeneration regeneration = DamageEffectEngine.combineRescue(triggered);
        if (regeneration != null) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    regeneration.duration(), regeneration.amplifier()));
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        float damage = event.getNewDamage();
        if (damage <= 0.0F) {
            return;
        }
        DamageEffectEngine.PreContext context = new DamageEffectEngine.PreContext(
                damage, player.getAbsorptionAmount(), profile(event.getSource()));
        List<EffectContribution> contributions = EquipmentService.resolve(player).contributions();
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(context, contributions);
        if (result.changed()) {
            event.setNewDamage(result.newDamage());
        }
    }

    private static DamageProfile profile(DamageSource source) {
        Set<TagKey<DamageType>> tags = new HashSet<>();
        source.typeHolder().tags().forEach(tags::add);
        return new DamageProfile(
                source.typeHolder().unwrapKey().map(key -> key.location()).orElse(null),
                tags);
    }
}
