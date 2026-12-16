package me.xjqsh.lesraisinsarmor.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModNetworkConfigTest {
    private static final AbilityConfigPayload BASE = new AbilityConfigPayload(true, true, true);

    @Test
    void equalPayloadsNeedNoWork() {
        ModNetwork.ConfigApplyPlan plan = ModNetwork.planConfigChange(BASE,
                new AbilityConfigPayload(true, true, true));
        assertTrue(plan.unchanged());
        assertFalse(plan.effectRules());
        assertFalse(plan.attributeRules());
        assertFalse(plan.scanRules());
    }

    @Test
    void scanToggleOnlyCancelsScans() {
        ModNetwork.ConfigApplyPlan plan = ModNetwork.planConfigChange(BASE,
                new AbilityConfigPayload(true, true, false));
        assertFalse(plan.unchanged());
        assertFalse(plan.effectRules());
        assertFalse(plan.attributeRules());
        assertTrue(plan.scanRules());
    }

    @Test
    void suitToggleRefreshesEffectsWithoutBaseRepair() {
        ModNetwork.ConfigApplyPlan plan = ModNetwork.planConfigChange(BASE,
                new AbilityConfigPayload(true, false, true));
        assertTrue(plan.effectRules());
        assertFalse(plan.attributeRules());
        assertFalse(plan.scanRules());
    }

    @Test
    void attributeToggleAlsoRepairsBaseAttributes() {
        ModNetwork.ConfigApplyPlan plan = ModNetwork.planConfigChange(BASE,
                new AbilityConfigPayload(false, true, true));
        assertTrue(plan.effectRules());
        assertTrue(plan.attributeRules());
        assertFalse(plan.scanRules());
    }

    @Test
    void missingPreviousSnapshotAppliesEverything() {
        ModNetwork.ConfigApplyPlan plan = ModNetwork.planConfigChange(null, BASE);
        assertTrue(plan.effectRules());
        assertTrue(plan.attributeRules());
        assertTrue(plan.scanRules());
    }
}
