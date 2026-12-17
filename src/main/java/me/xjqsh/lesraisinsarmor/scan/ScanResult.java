package me.xjqsh.lesraisinsarmor.scan;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Immutable domain result of a finished scan. Coordinates are copied and sorted nearest-first
 * (distance, then x/y/z); adapters pack them relative to the center without mutating this
 * value. The result-count limit is owned here and referenced by the protocol payload.
 */
public record ScanResult(int session, ResourceLocation dimension, BlockPos center, int durationTicks,
        List<BlockPos> positions) {
    public static final int MAX_POSITIONS = 256;
    public static final int MAX_DURATION_TICKS = 200;

    public ScanResult {
        if (session < 0) {
            throw new IllegalArgumentException("Negative scan session");
        }
        if (dimension == null || center == null) {
            throw new IllegalArgumentException("Scan result dimension and center are required");
        }
        if (durationTicks < 1 || durationTicks > MAX_DURATION_TICKS) {
            throw new IllegalArgumentException("Invalid scan duration");
        }
        BlockPos sortCenter = center.immutable();
        center = sortCenter;
        if (positions == null || positions.size() > MAX_POSITIONS) {
            throw new IllegalArgumentException("Scan result count exceeds " + MAX_POSITIONS);
        }
        List<BlockPos> copy = new ArrayList<>(positions.size());
        for (BlockPos position : positions) {
            if (position == null) {
                throw new IllegalArgumentException("Scan result position must not be null");
            }
            copy.add(position.immutable());
        }
        copy.sort(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(sortCenter))
                .thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));
        positions = List.copyOf(copy);
    }
}
