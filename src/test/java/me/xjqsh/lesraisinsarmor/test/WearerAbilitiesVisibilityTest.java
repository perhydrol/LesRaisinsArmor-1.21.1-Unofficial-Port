package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WearerAbilitiesVisibilityTest {
    private static final WearerAbilities SNIPER = new WearerAbilities(
            null, false, 0.75D, 0.95D, 40, 0.35D, 0.95D, 100,
            false, true, null, 1.0D, 1.0D);

    @Test
    void suitStealthOnlyAppliesWhileCrouching() {
        assertEquals(0.75D, SNIPER.visibility(100L, 0L, false, true));
        assertEquals(0.95D, SNIPER.visibility(100L, 0L, false, false));
    }

    @Test
    void stillnessReplacesTheSuitMultiplierOnlyWhileCrouching() {
        assertEquals(0.35D, SNIPER.visibility(100L, 0L, true, true));
        assertEquals(0.95D, SNIPER.visibility(100L, 0L, true, false));
    }

    @Test
    void exposureDisablesOnlyTheSuitStealth() {
        assertEquals(0.95D, SNIPER.visibility(100L, 200L, false, true));
        assertEquals(0.95D, SNIPER.visibility(100L, 200L, true, true));
    }

    @Test
    void singlePieceVisibilityStillAppliesWithoutCrouching() {
        WearerAbilities helmetOnly = new WearerAbilities(
                null, false, 0.95D, 0.95D, 0, 0.95D, 0.95D, 0,
                false, false, null, 1.0D, 1.0D);
        assertEquals(0.95D, helmetOnly.visibility(100L, 0L, false, false));
        assertTrue(helmetOnly.hasConditionalVisibility());
    }

    @Test
    void noVisibilityContributionIsNeutral() {
        assertFalse(WearerAbilities.NONE.hasConditionalVisibility());
        assertEquals(1.0D, WearerAbilities.NONE.visibility(0L, 0L, true, true));
    }
}
