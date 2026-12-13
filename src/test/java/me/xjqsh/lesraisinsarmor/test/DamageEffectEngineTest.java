package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageEffectEngine;
import me.xjqsh.lesraisinsarmor.effect.damage.DamageProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageEffectEngineTest {
    private static final ResourceLocation ATTACK = id("minecraft", "mob_attack");
    private static final DamageProfile PROFILE = new DamageProfile(ATTACK, Set.of());

    @Test
    void noContributionLeavesVanillaDamageUntouched() {
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 4, PROFILE), List.of());
        assertFalse(result.changed());
        assertEquals(10.0F, result.newDamage());
    }

    @Test
    void singleReductionAppliesOnlyToTheUnabsorbedPortion() {
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 4, PROFILE), List.of(reduction(0.15F)));
        assertTrue(result.changed());
        assertEquals(9.1F, result.newDamage(), 1.0E-6F);
    }

    @Test
    void multipleReductionsStackSequentially() {
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 4, PROFILE),
                List.of(reduction(0.15F), reduction(0.10F), reduction(0.05F), reduction(0.05F)));
        assertEquals(8.142475F, result.newDamage(), 1.0E-5F);
    }

    @Test
    void fullAbsorptionKeepsDamageAndReportsNoWrite() {
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 10, PROFILE), List.of(reduction(0.15F)));
        assertFalse(result.changed());
        assertEquals(10.0F, result.newDamage());
    }

    @Test
    void noFilterMatchesEveryDamageTypeIncludingArmorBypass() {
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.25F, null);
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0,
                        new DamageProfile(id("minecraft", "generic_kill"), Set.of())),
                List.of(contribution("unfiltered", reduction)));
        assertEquals(7.5F, result.newDamage(), 1.0E-6F);
    }

    @Test
    void zeroDamageIsIgnored() {
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(0, 0, PROFILE), List.of(reduction(0.15F)));
        assertFalse(result.changed());
        assertEquals(0.0F, result.newDamage());
    }

    @Test
    void exactTypeFilterOnlyMatchesThatDamageType() {
        ResolvedEffect.DamageReduction matching = new ResolvedEffect.DamageReduction(0.5F,
                ResolvedEffect.DamageFilter.ofType(ATTACK));
        ResolvedEffect.DamageReduction other = new ResolvedEffect.DamageReduction(0.5F,
                ResolvedEffect.DamageFilter.ofType(id("minecraft", "fall")));
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, PROFILE),
                List.of(contribution("a", matching), contribution("b", other)));
        assertEquals(5.0F, result.newDamage(), 1.0E-6F);
    }

    @Test
    void tagFilterMatchesProfileTags() {
        TagKey<DamageType> tag = TagKey.create(Registries.DAMAGE_TYPE, id("minecraft", "is_projectile"));
        DamageProfile tagged = new DamageProfile(ATTACK, Set.of(tag));
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.5F,
                ResolvedEffect.DamageFilter.ofTag(tag.location()));
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, tagged), List.of(contribution("tagged", reduction)));
        assertEquals(5.0F, result.newDamage(), 1.0E-6F);
    }

    @Test
    void rescueTriggersStrictlyBelowThreshold() {
        DamageEffectEngine.IncomingContext below = new DamageEffectEngine.IncomingContext(
                10, 20, 100, PROFILE);
        assertEquals(1, DamageEffectEngine.rescueCandidates(below, List.of(rescue(0.3F, 600))).size());

        DamageEffectEngine.IncomingContext exactly = new DamageEffectEngine.IncomingContext(
                10, 40, 100, PROFILE);
        assertTrue(DamageEffectEngine.rescueCandidates(exactly, List.of(rescue(0.3F, 600))).isEmpty());

        DamageEffectEngine.IncomingContext slightlyBelow = new DamageEffectEngine.IncomingContext(
                10.1F, 40, 100, PROFILE);
        assertEquals(1,
                DamageEffectEngine.rescueCandidates(slightlyBelow, List.of(rescue(0.3F, 600))).size());
    }

    @Test
    void multipleRescueSourcesAreEvaluatedBeforeAnyHealing() {
        DamageEffectEngine.IncomingContext context = new DamageEffectEngine.IncomingContext(
                10, 20, 100, PROFILE);
        List<EffectContribution> contributions = List.of(rescue("a", 0.3F, 600), rescue("b", 0.3F, 900));
        assertEquals(2, DamageEffectEngine.rescueCandidates(context, contributions).size());
    }

    @Test
    void rescueRegenerationIsCombinedWithoutRelyingOnVanillaMerging() {
        DamageEffectEngine.RescueRegeneration single = DamageEffectEngine.combineRescue(List.of(
                new DamageEffectEngine.RescueTrigger(rescue("a", 0.3F, 600), rescueEffect(100, 3))));
        assertEquals(100, single.duration());
        assertEquals(3, single.amplifier());

        DamageEffectEngine.RescueRegeneration combined = DamageEffectEngine.combineRescue(List.of(
                new DamageEffectEngine.RescueTrigger(rescue("a", 0.3F, 600), rescueEffect(100, 3)),
                new DamageEffectEngine.RescueTrigger(rescue("b", 0.3F, 900), rescueEffect(200, 1))));
        assertEquals(200, combined.duration());
        assertEquals(4, combined.amplifier());
    }

    @Test
    void emptyRescueSetHasNoRegeneration() {
        assertNull(DamageEffectEngine.combineRescue(List.of()));
    }

    @Test
    void zeroIncomingDamageCannotTriggerRescue() {
        DamageEffectEngine.IncomingContext context = new DamageEffectEngine.IncomingContext(
                0, 20, 100, PROFILE);
        assertTrue(DamageEffectEngine.rescueCandidates(context, List.of(rescue(0.3F, 600))).isEmpty());
    }

    private static EffectContribution reduction(float ratio) {
        return contribution("reduction/" + ratio, new ResolvedEffect.DamageReduction(ratio, null));
    }

    private static EffectContribution contribution(String key, ResolvedEffect effect) {
        String specKey = key.replaceAll("[^a-z0-9_]", "_");
        return new EffectContribution(new EffectSource.Innate(ArmorItem.Type.CHESTPLATE,
                id("lrarmor", "medical_chestplate"), key),
                new EffectSpec(EffectTypes.DAMAGE_REDUCTION, specKey, Map.of()), effect);
    }

    private static EffectContribution rescue(float threshold, int cooldown) {
        return rescue("rescue_" + cooldown, threshold, cooldown);
    }

    private static EffectContribution rescue(String key, float threshold, int cooldown) {
        return new EffectContribution(new EffectSource.Suit(id("lrarmor", "medical"),
                ArmorItem.Type.CHESTPLATE, key),
                new EffectSpec(EffectTypes.RESCUE, key, Map.of()),
                new ResolvedEffect.Rescue(threshold, cooldown, 100, 3));
    }

    private static ResolvedEffect.Rescue rescueEffect(int duration, int amplifier) {
        return new ResolvedEffect.Rescue(0.3F, 600, duration, amplifier);
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
