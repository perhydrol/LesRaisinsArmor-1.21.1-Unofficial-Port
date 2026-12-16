package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;

/**
 * Original scan parameters captured when a job is accepted. The original radius stays a float so
 * the final check can detect a change such as 12.5 to 12.6 even though both round to the same
 * integer traversal radius; only {@link #volumeRadius()} is rounded for {@link ScanVolume}.
 */
record ScanJobParams(float radius, int durationTicks, int cooldownTicks, int durabilityCost) {
    static ScanJobParams from(ResolvedEffect.Scan scan) {
        return new ScanJobParams(scan.radius(), scan.durationTicks(), scan.cooldownTicks(),
                scan.durabilityCost());
    }

    int volumeRadius() {
        return Math.round(radius);
    }

    boolean matches(ResolvedEffect.Scan scan) {
        return Float.compare(scan.radius(), radius) == 0
                && scan.durationTicks() == durationTicks
                && scan.cooldownTicks() == cooldownTicks
                && scan.durabilityCost() == durabilityCost;
    }
}
