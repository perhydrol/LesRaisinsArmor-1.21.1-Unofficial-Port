package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageEffectEngine;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NeoForge damage adapter. It is the only class that touches DamageContainer or mutable damage
 * events. Every effect type receives an immutable value snapshot and returns pure results; this
 * adapter merges those results and writes the damage value at most once per stage.
 *
 * <p>Stage choice follows 1.21.1 {@code LivingEntity.hurt}/{@code actuallyHurt}: Pre fires after
 * armor/enchantment/mob-effect reductions and before absorption is captured. Post fires after the
 * actual health loss, so medical rescue no longer predicts damage before shields or absorption.
 * Exposure is written only after a real, non-zero health loss.</p>
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class DamageEventHandler {
    private DamageEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !WearerTags.isWearer(victim)) {
            return;
        }
        float damage = event.getNewDamage();
        if (damage <= 0.0F) {
            return;
        }
        DamageEffectEngine.PreContext context = new DamageEffectEngine.PreContext(
                damage, victim.getAbsorptionAmount(), profile(event.getSource()));
        List<EffectContribution> contributions = EquipmentService.resolve(victim).contributions();
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(context, contributions);
        if (result.changed()) {
            event.setNewDamage(result.newDamage());
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getNewDamage() <= 0.0F) {
            return;
        }

        // A lethal hit still counts as an attack for the attacker's exposure rules. The victim's
        // own rescue and hurt-exposure responses only make sense while it is still alive.
        if (victim.isAlive() && WearerTags.isWearer(victim)) {
            List<EffectContribution> contributions = EquipmentService.resolve(victim).contributions();
            applyRescue(victim, event.getNewDamage(), contributions);
            applyExposure(victim, contributions, false);
        }

        LivingEntity attacker = responsibleAttacker(event.getSource());
        if (attacker != null && attacker != victim && WearerTags.isWearer(attacker)) {
            applyExposure(attacker, EquipmentService.resolve(attacker).contributions(), true);
        }
    }

    private static void applyRescue(LivingEntity victim, float actualDamage,
            List<EffectContribution> contributions) {
        List<DamageEffectEngine.RescueTrigger> candidates = DamageEffectEngine.rescueCandidatesAfterDamage(
                victim.getHealth(), victim.getMaxHealth(), actualDamage, contributions);
        if (candidates.isEmpty()) {
            return;
        }
        List<DamageEffectEngine.RescueTrigger> triggered = new ArrayList<>();
        for (DamageEffectEngine.RescueTrigger trigger : candidates) {
            if (EffectStateService.isOnCooldown(victim, trigger.contribution().source())) {
                continue;
            }
            if (!EffectStateService.setCooldown(victim, trigger.contribution().source(),
                    trigger.effect().cooldownTicks())) {
                continue;
            }
            triggered.add(trigger);
        }
        DamageEffectEngine.RescueRegeneration regeneration = DamageEffectEngine.combineRescue(triggered);
        if (regeneration != null) {
            victim.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    regeneration.duration(), regeneration.amplifier()));
        }
    }

    private static void applyExposure(LivingEntity wearer, List<EffectContribution> contributions,
            boolean attack) {
        for (EffectContribution contribution : contributions) {
            if (!(contribution.effect() instanceof ResolvedEffect.Exposure exposure)) {
                continue;
            }
            if (attack ? !exposure.onAttack() : !exposure.onHurt()) {
                continue;
            }
            EffectStateService.setExposure(wearer, contribution.source(), exposure.ticks());
        }
    }

    /**
     * Resolves the responsible living attacker without assuming a player. Projectile owners are
     * used before the damage source entity so an arrow fired by a maid is not credited to nobody.
     */
    private static LivingEntity responsibleAttacker(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity owner) {
            return owner;
        }
        return source.getEntity() instanceof LivingEntity living ? living : null;
    }

    public static DamageProfile profile(DamageSource source) {
        Set<TagKey<DamageType>> tags = new HashSet<>();
        source.typeHolder().tags().forEach(tags::add);
        return new DamageProfile(
                source.typeHolder().unwrapKey().map(key -> key.location()).orElse(null),
                tags);
    }
}
