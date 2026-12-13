package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.SuitEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {
    public static final MobEffect TOUGH_EFFECT = new SuitEffect(MobEffectCategory.BENEFICIAL, 0x000000, "attacker")
            .addAttributeModifier(Attributes.ARMOR_TOUGHNESS,
                    modifierId("tough", "armor_toughness"), 15, Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE,
                    modifierId("tough", "knockback_resistance"), 0.25D, Operation.ADD_VALUE);
    public static final MobEffect LIGHT_LEG_EFFECT = new SuitEffect(MobEffectCategory.BENEFICIAL, 0x000000, "scout")
            .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    modifierId("light_leg", "movement_speed"), 0.025, Operation.ADD_VALUE);
    public static final MobEffect HEAVY_EFFECT = new SuitEffect(MobEffectCategory.BENEFICIAL, 0x000000, "defender")
            .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    modifierId("heavy_armor", "movement_speed"), -0.02, Operation.ADD_VALUE);
    public static final MobEffect RESCUE_EFFECT = new SuitEffect(MobEffectCategory.BENEFICIAL, 0x000000, "medical");

    public static final DeferredRegister<MobEffect> REGISTER =
            DeferredRegister.create(Registries.MOB_EFFECT, LesRaisinsArmor.MOD_ID);
    public static final DeferredHolder<MobEffect, MobEffect> TOUGH = REGISTER.register("tough", () -> TOUGH_EFFECT);
    public static final DeferredHolder<MobEffect, MobEffect> LIGHT_LEG =
            REGISTER.register("light_leg", () -> LIGHT_LEG_EFFECT);
    public static final DeferredHolder<MobEffect, MobEffect> HEAVY_ARMOR =
            REGISTER.register("heavy_armor", () -> HEAVY_EFFECT);
    public static final DeferredHolder<MobEffect, MobEffect> RESCUE = REGISTER.register("rescue", () -> RESCUE_EFFECT);
    public static final DeferredHolder<MobEffect, MobEffect> RESCUE_COOLDOWN = REGISTER.register("rescue_cooldown",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x000000) {
            });

    private ModEffects() {
    }

    private static ResourceLocation modifierId(String effect, String attribute) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "effect/" + effect + "/" + attribute);
    }
}
