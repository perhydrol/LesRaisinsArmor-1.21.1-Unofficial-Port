package me.xjqsh.lesraisinsarmor.scan;

import net.minecraft.core.BlockPos;

/**
 * Deterministic cubic iteration with a sphere predicate. The cursor is a plain integer so a scan
 * job stores no position list and the global budget counts every visited candidate.
 */
public record ScanVolume(int radius) {
    public ScanVolume {
        if (radius < 1 || radius > 16) {
            throw new IllegalArgumentException("Scan radius must be in [1, 16]");
        }
    }

    public int side() {
        return radius * 2 + 1;
    }

    public int total() {
        int side = side();
        return side * side * side;
    }

    public BlockPos offset(int index, BlockPos center) {
        int side = side();
        int x = index / (side * side) - radius;
        int rem = index % (side * side);
        int y = rem / side - radius;
        int z = rem % side - radius;
        return center.offset(x, y, z);
    }

    public boolean inside(int index) {
        int side = side();
        int x = index / (side * side) - radius;
        int rem = index % (side * side);
        int y = rem / side - radius;
        int z = rem % side - radius;
        return x * x + y * y + z * z <= radius * radius;
    }
}
