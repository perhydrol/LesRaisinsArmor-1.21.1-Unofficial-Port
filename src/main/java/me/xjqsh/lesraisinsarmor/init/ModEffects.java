package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Legacy mob-effect IDs kept registered for old save compatibility. Gameplay effects are now
 * resolved from armor definitions; these entries intentionally carry no attribute modifiers and
 * are not applied by the new system.
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> REGISTER =
            DeferredRegister.create(Registries.MOB_EFFECT, LesRaisinsArmor.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> TOUGH =
            REGISTER.register("tough", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x000000) {
            });
    public static final DeferredHolder<MobEffect, MobEffect> LIGHT_LEG =
            REGISTER.register("light_leg", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x000000) {
            });
    public static final DeferredHolder<MobEffect, MobEffect> HEAVY_ARMOR =
            REGISTER.register("heavy_armor", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x000000) {
            });
    public static final DeferredHolder<MobEffect, MobEffect> RESCUE =
            REGISTER.register("rescue", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x000000) {
            });
    public static final DeferredHolder<MobEffect, MobEffect> RESCUE_COOLDOWN =
            REGISTER.register("rescue_cooldown", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x000000) {
            });

    private ModEffects() {
    }
}
