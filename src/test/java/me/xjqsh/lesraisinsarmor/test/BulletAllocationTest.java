package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.datagen.BulletAllocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BulletAllocationTest {
    private static final double EPSILON = 1.0E-9D;
    private static final List<ArmorItem.Type> PARTS = List.of(ArmorItem.Type.HELMET,
            ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);

    @Test
    void fourPiecePartsAndFullRewardReconstructTheSuitTarget() {
        Map<String, Double> targets = Map.ofEntries(
                Map.entry("chemical_protective", 0.05D),
                Map.entry("armored_chemical", 0.18D),
                Map.entry("attacker", 0.20D),
                Map.entry("defender", 0.30D),
                Map.entry("scout", 0.10D),
                Map.entry("sniper", 0.12D),
                Map.entry("medical", 0.12D),
                Map.entry("atf", 0.08D),
                Map.entry("atf_vest", 0.25D),
                Map.entry("dea", 0.08D),
                Map.entry("dea_armed", 0.20D),
                Map.entry("fbi", 0.12D),
                Map.entry("fbi_armed", 0.35D),
                Map.entry("irs", 0.05D),
                Map.entry("joker", 0.03D));
        targets.forEach((suit, target) -> {
            double remaining = 1.0D;
            for (ArmorItem.Type part : PARTS) {
                remaining *= 1.0D - BulletAllocation.partRatio(suit, part);
            }
            remaining *= 1.0D - BulletAllocation.fullRatio(suit);
            assertEquals(1.0D - target, remaining, EPSILON, suit);
        });
    }

    @Test
    void jokerMixedUsesArmedHeadChestAndNormalLegsBoots() {
        double remaining = 1.0D;
        remaining *= 1.0D - BulletAllocation.partRatio("joker_armed", ArmorItem.Type.HELMET);
        remaining *= 1.0D - BulletAllocation.partRatio("joker_armed", ArmorItem.Type.CHESTPLATE);
        remaining *= 1.0D - BulletAllocation.partRatio("joker", ArmorItem.Type.LEGGINGS);
        remaining *= 1.0D - BulletAllocation.partRatio("joker", ArmorItem.Type.BOOTS);
        remaining *= 1.0D - BulletAllocation.fullRatio("joker_mixed");
        assertEquals(0.85D, remaining, EPSILON);
    }

    @Test
    void armedPairHasNoFullRewardAndStaysBelowTheMixedTarget() {
        assertEquals(0.0D, BulletAllocation.fullRatio("joker_armed_pair"));
        double remaining = (1.0D - BulletAllocation.partRatio("joker_armed", ArmorItem.Type.HELMET))
                * (1.0D - BulletAllocation.partRatio("joker_armed", ArmorItem.Type.CHESTPLATE));
        assertTrue(remaining > 0.85D);
    }

    @Test
    void unknownSuitsContributeNothing() {
        assertEquals(0.0D, BulletAllocation.partRatio("unknown", ArmorItem.Type.HELMET));
        assertEquals(0.0D, BulletAllocation.fullRatio("unknown"));
    }
}
