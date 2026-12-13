package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LesRaisinsArmor.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<InstalledPlugins>> INSTALLED_PLUGINS =
            REGISTER.registerComponentType("installed_plugins", builder -> builder
                    .persistent(InstalledPlugins.CODEC)
                    .networkSynchronized(InstalledPlugins.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EffectStates>> EFFECT_STATES =
            REGISTER.registerComponentType("effect_states", builder -> builder
                    .persistent(EffectStates.CODEC)
                    .networkSynchronized(EffectStates.STREAM_CODEC));

    private ModDataComponents() {
    }
}
