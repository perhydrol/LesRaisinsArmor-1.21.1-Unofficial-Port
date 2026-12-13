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
    void rescueTriggersStrictlyBelowThresholdAfterActualDamage() {
        assertEquals(1, DamageEffectEngine.rescueCandidatesAfterDamage(
                10, 100, 10, List.of(rescue(0.3F, 600))).size());
        assertTrue(DamageEffectEngine.rescueCandidatesAfterDamage(
                30, 100, 10, List.of(rescue(0.3F, 600))).isEmpty());
        assertEquals(1, DamageEffectEngine.rescueCandidatesAfterDamage(
                29.9F, 100, 10.1F, List.of(rescue(0.3F, 600))).size());
    }

    @Test
    void multipleRescueSourcesAreEvaluatedBeforeAnyHealing() {
        List<EffectContribution> contributions = List.of(rescue("a", 0.3F, 600), rescue("b", 0.3F, 900));
        assertEquals(2, DamageEffectEngine.rescueCandidatesAfterDamage(
                20, 100, 10, contributions).size());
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
    void zeroActualDamageCannotTriggerRescue() {
        assertTrue(DamageEffectEngine.rescueCandidatesAfterDamage(
                20, 100, 0, List.of(rescue(0.3F, 600))).isEmpty());
    }

    @Test
    void bulletReductionAppliesOnlyToBulletProfile() {
        DamageProfile bullet = new DamageProfile(id("tacz", "bullet"),
                Set.of(me.xjqsh.lesraisinsarmor.data.ModTags.BULLETS));
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.5F,
                ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.BULLET));
        DamageEffectEngine.PreResult hit = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, bullet),
                List.of(contribution("bullet", reduction)));
        assertEquals(5.0F, hit.newDamage(), 1.0E-6F);
        DamageEffectEngine.PreResult normal = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, PROFILE),
                List.of(contribution("bullet", reduction)));
        assertFalse(normal.changed());
    }

    @Test
    void projectileCategoryExcludesBullets() {
        DamageProfile bullet = new DamageProfile(id("tacz", "bullet"),
                Set.of(me.xjqsh.lesraisinsarmor.data.ModTags.BULLETS,
                        net.minecraft.tags.DamageTypeTags.IS_PROJECTILE));
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.5F,
                ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.PROJECTILE));
        DamageEffectEngine.PreResult hit = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, bullet),
                List.of(contribution("projectile", reduction)));
        assertFalse(hit.changed());
    }

    @Test
    void armorBypassingBulletHalvesTheCombinedBulletReductionRate() {
        DamageProfile bullet = new DamageProfile(id("tacz", "bullet_ignore_armor"),
                Set.of(me.xjqsh.lesraisinsarmor.data.ModTags.BULLETS,
                        net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR));
        ResolvedEffect.DamageReduction reduction = new ResolvedEffect.DamageReduction(0.2F,
                ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.BULLET));
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 0, bullet),
                List.of(contribution("bullet", reduction)));
        assertEquals(9.0F, result.newDamage(), 1.0E-6F);
    }

    @Test
    void generalBulletAndVulnerabilityMultiplyAfterAbsorption() {
        DamageProfile bullet = new DamageProfile(id("tacz", "bullet"),
                Set.of(me.xjqsh.lesraisinsarmor.data.ModTags.BULLETS));
        EffectContribution general = contribution("general",
                new ResolvedEffect.DamageReduction(0.10F, null));
        EffectContribution bulletReduction = contribution("bullet",
                new ResolvedEffect.DamageReduction(0.20F,
                        ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.BULLET)));
        EffectContribution vulnerability = contribution("vulnerability",
                new ResolvedEffect.DamageVulnerability(0.10F,
                        ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.BULLET)));
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 4, bullet),
                List.of(general, bulletReduction, vulnerability));
        assertEquals(4.0F + 6.0F * 0.9F * 0.8F * 1.1F, result.newDamage(), 1.0E-5F);
    }

    @Test
    void damageImmunityRemovesOnlyTheUnabsorbedPortion() {
        EffectContribution immunity = contribution("immunity", new ResolvedEffect.DamageImmunity(
                ResolvedEffect.DamageFilter.ofCategory(ResolvedEffect.DamageFilter.Category.FIRE)));
        DamageProfile fire = new DamageProfile(id("minecraft", "in_fire"),
                Set.of(net.minecraft.tags.DamageTypeTags.IS_FIRE));
        DamageEffectEngine.PreResult result = DamageEffectEngine.reduce(
                new DamageEffectEngine.PreContext(10, 3, fire), List.of(immunity));
        assertEquals(3.0F, result.newDamage(), 1.0E-6F);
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
