package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.network.ScanResultPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScanResultTest {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");

    @Test
    void positionsAreCopiedAndReadOnly() {
        List<BlockPos> source = new ArrayList<>(List.of(new BlockPos(1, 2, 3)));
        ScanResult result = new ScanResult(1, OVERWORLD, BlockPos.ZERO, 100, source);
        source.add(new BlockPos(4, 5, 6));

        assertEquals(List.of(new BlockPos(1, 2, 3)), result.positions());
        assertThrows(UnsupportedOperationException.class, () -> result.positions().add(BlockPos.ZERO));
    }

    @Test
    void positionsAreSortedNearestFirst() {
        ScanResult result = new ScanResult(1, OVERWORLD, BlockPos.ZERO, 100,
                List.of(new BlockPos(2, 0, 0), new BlockPos(0, 0, 0), new BlockPos(1, 0, 0),
                        new BlockPos(2, 0, -1)));
        assertEquals(List.of(new BlockPos(0, 0, 0), new BlockPos(1, 0, 0),
                new BlockPos(2, 0, 0), new BlockPos(2, 0, -1)), result.positions());
    }

    @Test
    void centerIsCopiedIndependentlyOfTheCaller() {
        BlockPos.MutableBlockPos center = new BlockPos.MutableBlockPos(10, 64, -5);
        ScanResult result = new ScanResult(1, OVERWORLD, center, 100,
                List.of(new BlockPos(11, 64, -5)));
        center.move(100, 0, 0);

        assertEquals(new BlockPos(10, 64, -5), result.center());
    }

    @Test
    void invalidValuesAndOversizedResultsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(-1, OVERWORLD,
                BlockPos.ZERO, 100, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, null,
                BlockPos.ZERO, 100, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, OVERWORLD,
                null, 100, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, OVERWORLD,
                BlockPos.ZERO, 0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, OVERWORLD,
                BlockPos.ZERO, ScanResult.MAX_DURATION_TICKS + 1, List.of()));
        List<BlockPos> tooMany = new ArrayList<>();
        for (int i = 0; i <= ScanResult.MAX_POSITIONS; i++) {
            tooMany.add(BlockPos.ZERO);
        }
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, OVERWORLD,
                BlockPos.ZERO, 100, tooMany));
        assertThrows(IllegalArgumentException.class, () -> new ScanResult(1, OVERWORLD,
                BlockPos.ZERO, 100, java.util.Collections.singletonList(null)));
    }

    @Test
    void protocolLimitsReferenceTheDomainLimits() {
        assertEquals(ScanResult.MAX_POSITIONS, ScanResultPayload.MAX_RESULTS);
        assertEquals(ScanResult.MAX_DURATION_TICKS, ScanResultPayload.MAX_DURATION_TICKS);
    }
}
