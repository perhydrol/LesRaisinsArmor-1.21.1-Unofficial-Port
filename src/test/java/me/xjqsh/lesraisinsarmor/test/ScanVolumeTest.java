package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.scan.ScanVolume;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanVolumeTest {
    @Test
    void cursorVisitsEveryPositionExactlyOnceAndStaysInsideTheSphere() {
        ScanVolume volume = new ScanVolume(3);
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        int inside = 0;
        for (int i = 0; i < volume.total(); i++) {
            BlockPos pos = volume.offset(i, BlockPos.ZERO);
            assertTrue(visited.add(pos));
            if (volume.inside(i)) {
                inside++;
                assertTrue(pos.distSqr(BlockPos.ZERO) <= 9);
            }
        }
        assertEquals(volume.total(), visited.size());
        assertTrue(inside > 0 && inside < volume.total());
    }

    @Test
    void radiusBoundsAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> new ScanVolume(0));
        assertThrows(IllegalArgumentException.class, () -> new ScanVolume(17));
        assertFalse(new ScanVolume(1).inside(0));
    }

    @Test
    void centerOffsetIsDeterministic() {
        ScanVolume volume = new ScanVolume(2);
        BlockPos center = new BlockPos(10, 20, 30);
        BlockPos first = volume.offset(0, center);
        assertEquals(first, volume.offset(0, center));
        assertEquals(center.offset(-2, -2, -2), first);
    }
}
