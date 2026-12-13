package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.EffectDescriptions;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import net.minecraft.core.RegistryAccess;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectDescriptionsTest {
    @Test
    void activeScanParametersAreFormattedWithoutAPlayer() {
        EffectSpec spec = new EffectSpec(EffectTypes.SCAN, "scan",
                Map.of("radius", "12", "duration_ticks", "100",
                        "cooldown_ticks", "600", "durability_cost", "2"));
        var line = EffectDescriptions.describe(spec, EffectDescriptions.Context.EMPTY);
        assertNotNull(line);
        assertFalse(line.getString().isBlank());
    }

    @Test
    void negativeEffectsUseRedAndPositiveEffectsUseBlue() {
        ResolvedEffect vulnerability = new ResolvedEffect.DamageVulnerability(0.25F, null);
        ResolvedEffect reduction = new ResolvedEffect.DamageReduction(0.25F, null);
        assertTrue(EffectDescriptions.negative(vulnerability));
        assertFalse(EffectDescriptions.negative(reduction));
        assertEquals(net.minecraft.ChatFormatting.RED, EffectDescriptions.style(vulnerability));
        assertEquals(net.minecraft.ChatFormatting.BLUE, EffectDescriptions.style(reduction));
    }

    @Test
    void missingDamageRegistryHidesOnlyTheUnavailableFilterLine() {
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.25F,
                ResolvedEffect.DamageFilter.ofType(TestDefinitions.id("minecraft", "arrow")));
        assertNotNull(EffectDescriptions.describe(reduction, EffectDescriptions.Context.EMPTY));
        assertNull(EffectDescriptions.describe(reduction,
                new EffectDescriptions.Context(RegistryAccess.EMPTY)));
    }

    @Test
    void numericFormattingKeepsIntegersCompact() {
        assertEquals("1", EffectDescriptions.format(1.0D));
        assertEquals("-0.25", EffectDescriptions.format(-0.25D));
        assertEquals("1.50", EffectDescriptions.format(1.5D));
    }

    @Test
    void effectLinesAreIndependentMutableCopies() {
        EffectSpec spec = new EffectSpec(EffectTypes.SCAN, "scan",
                Map.of("radius", "8", "duration_ticks", "100",
                        "cooldown_ticks", "600", "durability_cost", "2"));
        List<net.minecraft.network.chat.Component> first =
                EffectDescriptions.lines(List.of(spec), EffectDescriptions.Context.EMPTY);
        List<net.minecraft.network.chat.Component> second =
                EffectDescriptions.lines(List.of(spec), EffectDescriptions.Context.EMPTY);
        assertEquals(first, second);
        assertFalse(first == second);
    }
}
