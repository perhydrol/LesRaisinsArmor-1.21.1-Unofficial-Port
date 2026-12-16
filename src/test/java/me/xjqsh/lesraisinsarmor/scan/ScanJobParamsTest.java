package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanJobParamsTest {
    @Test
    void decimalRadiusKeepsTheOriginalValueForTheFinalCheck() {
        ResolvedEffect.Scan scan = scan("12.5", "100", "600", "2");
        ScanJobParams params = ScanJobParams.from(scan);

        assertEquals(13, params.volumeRadius());
        assertTrue(params.matches(scan));
        assertFalse(params.matches(scan("12.6", "100", "600", "2")));
        assertFalse(params.matches(scan("12.4", "100", "600", "2")));
    }

    @Test
    void integerBoundaryRadiiKeepTheirRoundedVolume() {
        ResolvedEffect.Scan low = scan("1", "100", "600", "2");
        ResolvedEffect.Scan high = scan("16", "100", "600", "2");

        assertEquals(1, ScanJobParams.from(low).volumeRadius());
        assertEquals(16, ScanJobParams.from(high).volumeRadius());
        assertTrue(ScanJobParams.from(low).matches(low));
        assertTrue(ScanJobParams.from(high).matches(high));
    }

    @Test
    void otherParametersStillInvalidateTheJob() {
        ResolvedEffect.Scan original = scan("12.5", "100", "600", "2");
        ScanJobParams params = ScanJobParams.from(original);

        assertFalse(params.matches(scan("12.5", "101", "600", "2")));
        assertFalse(params.matches(scan("12.5", "100", "601", "2")));
        assertFalse(params.matches(scan("12.5", "100", "600", "3")));
    }

    private static ResolvedEffect.Scan scan(String radius, String duration, String cooldown, String cost) {
        return (ResolvedEffect.Scan) EffectTypes.resolve(new EffectSpec(EffectTypes.SCAN, "scan",
                Map.of("radius", radius, "duration_ticks", duration, "cooldown_ticks", cooldown,
                        "durability_cost", cost))).getOrThrow();
    }
}
