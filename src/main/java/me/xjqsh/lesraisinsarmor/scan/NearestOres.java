package me.xjqsh.lesraisinsarmor.scan;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Bounded nearest-position selection. It scans every candidate exactly once and keeps the closest
 * {@code capacity} positions, replacing the current farthest entry when a closer one arrives. This
 * avoids the old first-N-then-sort behaviour, which could miss nearer ores later in the sphere.
 */
public final class NearestOres {
    private final Comparator<BlockPos> nearestOrder;
    private final PriorityQueue<BlockPos> farthestFirst;
    private final int capacity;
    private boolean truncated;

    public NearestOres(BlockPos center, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Nearest ore capacity must be positive");
        }
        this.capacity = capacity;
        this.nearestOrder = Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(center))
                .thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ);
        this.farthestFirst = new PriorityQueue<>(capacity, nearestOrder.reversed());
    }

    public void offer(BlockPos pos) {
        BlockPos candidate = pos.immutable();
        if (farthestFirst.size() < capacity) {
            farthestFirst.add(candidate);
            return;
        }
        truncated = true;
        BlockPos farthest = farthestFirst.peek();
        if (farthest != null && nearestOrder.compare(candidate, farthest) < 0) {
            farthestFirst.poll();
            farthestFirst.add(candidate);
        }
    }

    public boolean isEmpty() {
        return farthestFirst.isEmpty();
    }

    public boolean truncated() {
        return truncated;
    }

    public List<BlockPos> sorted() {
        List<BlockPos> result = new ArrayList<>(farthestFirst);
        result.sort(nearestOrder);
        return List.copyOf(result);
    }
}
