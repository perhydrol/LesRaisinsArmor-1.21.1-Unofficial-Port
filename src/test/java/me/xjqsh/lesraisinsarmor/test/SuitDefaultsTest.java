package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.datagen.SuitDataProvider;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SuitDefaultsTest {
    @Test
    void sniperOnlyExposesOnHurt() {
        assertEquals(List.of(new ResolvedEffect.Exposure(100, false, true)),
                effects(SuitDataProvider.SNIPER, ResolvedEffect.Exposure.class));
        assertEquals(List.of(new ResolvedEffect.Visibility(0.75, 40, 0.35)),
                effects(SuitDataProvider.SNIPER, ResolvedEffect.Visibility.class));
    }

    @Test
    void deaTiersResistDebuffsWithoutPoisonProtection() {
        var weakness = ResourceLocation.withDefaultNamespace("weakness");
        var slowness = ResourceLocation.withDefaultNamespace("slowness");
        var blindness = ResourceLocation.withDefaultNamespace("blindness");
        var nausea = ResourceLocation.withDefaultNamespace("nausea");
        assertEquals(List.of(), effects(SuitDataProvider.DEA, ResolvedEffect.EffectImmunity.class));
        assertEquals(List.of(new ResolvedEffect.EffectDuration(List.of(slowness, weakness), 0.60)),
                effects(SuitDataProvider.DEA, ResolvedEffect.EffectDuration.class));
        assertEquals(List.of(new ResolvedEffect.EffectImmunity(Set.of(nausea))),
                effects(SuitDataProvider.DEA_ARMED, ResolvedEffect.EffectImmunity.class));
        assertEquals(List.of(new ResolvedEffect.EffectDuration(List.of(blindness, slowness, weakness), 0.60)),
                effects(SuitDataProvider.DEA_ARMED, ResolvedEffect.EffectDuration.class));
    }

    private static List<ResolvedEffect> effects(ResourceLocation suit, Class<? extends ResolvedEffect> type) {
        return SuitDataProvider.defaults().get(suit).effects().stream()
                .map(spec -> EffectTypes.resolve(spec).getOrThrow())
                .filter(type::isInstance)
                .toList();
    }
}
