package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.scan.NearestOres;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NearestOresTest {
    @Test
    void keepsTheClosestCandidatesRegardlessOfVisitOrder() {
        NearestOres ores = new NearestOres(BlockPos.ZERO, 3);
        ores.offer(new BlockPos(5, 0, 0));
        ores.offer(new BlockPos(1, 0, 0));
        ores.offer(new BlockPos(4, 0, 0));
        ores.offer(new BlockPos(2, 0, 0));
        ores.offer(new BlockPos(3, 0, 0));

        assertEquals(List.of(new BlockPos(1, 0, 0), new BlockPos(2, 0, 0),
                new BlockPos(3, 0, 0)), ores.sorted());
        assertTrue(ores.truncated());
    }

    @Test
    void tiesUseStableCoordinateOrder() {
        NearestOres ores = new NearestOres(BlockPos.ZERO, 2);
        ores.offer(new BlockPos(1, 0, 0));
        ores.offer(new BlockPos(0, 1, 0));
        ores.offer(new BlockPos(0, 0, 1));

        assertEquals(List.of(new BlockPos(0, 0, 1), new BlockPos(0, 1, 0)), ores.sorted());
        assertTrue(ores.truncated());
    }

    @Test
    void belowCapacityDoesNotReportTruncation() {
        NearestOres ores = new NearestOres(new BlockPos(10, 20, 30), 4);
        ores.offer(new BlockPos(10, 20, 30));
        ores.offer(new BlockPos(11, 20, 30));

        assertEquals(2, ores.sorted().size());
        assertFalse(ores.truncated());
        assertFalse(ores.isEmpty());
    }
}
