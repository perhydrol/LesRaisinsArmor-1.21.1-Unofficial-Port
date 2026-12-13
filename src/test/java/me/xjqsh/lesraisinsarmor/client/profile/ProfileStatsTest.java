package me.xjqsh.lesraisinsarmor.client.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileStatsTest {
    @Test
    void nearestRankPercentilesAreExactForSmallSamples() {
        long[] sorted = new long[100];
        for (int i = 0; i < sorted.length; i++) {
            sorted[i] = i + 1;
        }

        assertEquals(50.0, ProfileStats.percentile(sorted, 0.50));
        assertEquals(95.0, ProfileStats.percentile(sorted, 0.95));
        assertEquals(99.0, ProfileStats.percentile(sorted, 0.99));
    }

    @Test
    void p99IsMarkedLowConfidenceBelowOneHundredSamples() {
        long[] raw = new long[99];
        for (int i = 0; i < raw.length; i++) {
            raw[i] = i + 1;
        }
        ProfileStats stats = ProfileStats.fromNanos(raw, raw.length, 99, 0, 1.0);
        assertTrue(stats.lowConfidence());
        assertEquals(99.0, stats.max(), 0.0001);
    }

    @Test
    void noSamplesIsUnavailable() {
        ProfileStats stats = ProfileStats.fromNanos(new long[0], 0, 12, 3, 1_000.0);
        assertTrue(!stats.available());
        assertTrue(Double.isNaN(stats.p50()));
        assertEquals(12, stats.calls());
        assertEquals(3, stats.droppedSamples());
    }
}
