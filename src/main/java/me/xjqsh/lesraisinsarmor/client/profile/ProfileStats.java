package me.xjqsh.lesraisinsarmor.client.profile;

import java.util.Arrays;

/**
 * Immutable percentile summary for a bounded raw nano-time sample buffer.
 * <p>
 * Percentiles use the nearest-rank definition on an ascending copy of the samples. The input array
 * is never retained, so callers can keep reusing their capture buffer until it is replaced by the
 * session that owns it.
 */
public record ProfileStats(long calls, int samples, long droppedSamples, double p50, double p95,
        double p99, double max, boolean lowConfidence) {
    public static ProfileStats empty(long calls, long droppedSamples) {
        return new ProfileStats(calls, 0, droppedSamples, Double.NaN, Double.NaN, Double.NaN,
                Double.NaN, false);
    }

    public static ProfileStats fromNanos(long[] raw, int count, long calls, long droppedSamples,
            double divisor) {
        if (count <= 0) {
            return empty(calls, droppedSamples);
        }
        long[] sorted = Arrays.copyOf(raw, count);
        Arrays.sort(sorted);
        return new ProfileStats(calls, count, droppedSamples,
                percentile(sorted, 0.50) / divisor,
                percentile(sorted, 0.95) / divisor,
                percentile(sorted, 0.99) / divisor,
                sorted[sorted.length - 1] / divisor,
                count < 100);
    }

    /**
     * Nearest-rank percentile. {@code percentile} is in the inclusive range 0..1.
     */
    public static double percentile(long[] sorted, double percentile) {
        if (sorted.length == 0) {
            return Double.NaN;
        }
        int rank = (int) Math.ceil(percentile * sorted.length);
        int index = Math.max(1, Math.min(sorted.length, rank)) - 1;
        return sorted[index];
    }

    public boolean available() {
        return samples > 0;
    }
}
