package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanAbilityTest {
    @Test
    void firstContributionWinsEvenWhenALaterRadiusIsLarger() {
        EffectContribution small = contribution("helmet", 4.0F, "first", ArmorItem.Type.HELMET);
        EffectContribution large = contribution("chestplate", 16.0F, "second", ArmorItem.Type.CHESTPLATE);
        ScanAbility selected = ScanAbility.first(List.of(small, large));
        assertEquals(small.source(), selected.source());
        assertEquals(4.0F, selected.effect().radius());
    }

    @Test
    void abilityCacheUsesTheSameSelectionRule() {
        EffectContribution small = contribution("helmet", 4.0F, "first", ArmorItem.Type.HELMET);
        EffectContribution large = contribution("chestplate", 16.0F, "second", ArmorItem.Type.CHESTPLATE);
        assertEquals(small.effect(), AbilityCache.derive(List.of(small, large)).scan());
    }

    @Test
    void noContributionReturnsNull() {
        assertNull(ScanAbility.first(List.of()));
        assertNull(ScanAbility.first(null));
    }

    @Test
    void selectionKeepsTheFullSourceNotOnlyParameters() {
        EffectContribution selected = contribution("helmet", 4.0F, "first", ArmorItem.Type.HELMET);
        assertSame(selected.source(), ScanAbility.first(List.of(selected)).source());
    }

    @Test
    void durabilityMustBeStrictlyGreaterThanTheCost() {
        assertFalse(ScanAbility.hasDurability(10, 8, 2, false));
        assertTrue(ScanAbility.hasDurability(10, 7, 2, false));
        assertTrue(ScanAbility.hasDurability(10, 10, 2, true));
        assertFalse(ScanAbility.hasDurability(10, 0, -1, false));
    }

    private static EffectContribution contribution(String key, float radius, String id,
            ArmorItem.Type slot) {
        EffectSpec spec = new EffectSpec(EffectTypes.SCAN, key,
                Map.of("radius", Float.toString(radius), "duration_ticks", "100",
                        "cooldown_ticks", "600", "durability_cost", "2"));
        ResolvedEffect.Scan scan = (ResolvedEffect.Scan) EffectTypes.resolve(spec).result().orElseThrow();
        EffectSource source = new EffectSource.Innate(slot, TestDefinitions.id(id + "_helmet"), key);
        return new EffectContribution(source, spec, scan);
    }
}
