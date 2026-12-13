package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.ScanClientState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanClientStateResultTest {
    private static final ResourceLocation OVERWORLD = TestDefinitions.id("minecraft", "overworld");

    @Test
    void fadeUsesTheAbsoluteEndTick() {
        ScanClientState.Result result = result(1000L, 1100L);
        assertEquals(1.0F, result.fadeAlpha(1000L));
        assertEquals(1.0F, result.fadeAlpha(1088L));
        assertEquals(0.5F, result.fadeAlpha(1094L));
        assertEquals(0.0F, result.fadeAlpha(1100L));
        assertEquals(0.0F, result.fadeAlpha(1105L));
    }

    @Test
    void revealRadiusGrowsDuringTheFirstEightTicks() {
        ScanClientState.Result result = result(1000L, 1100L);
        assertEquals(0.0D, result.revealRadius(1000L));
        assertEquals(6.0D, result.revealRadius(1004L));
        assertEquals(12.0D, result.revealRadius(1008L));
        assertEquals(12.0D, result.revealRadius(1050L));
    }

    @Test
    void expiryUsesTheRecordedDuration() {
        ScanClientState.Result result = result(1000L, 1100L);
        assertFalse(result.expired(1000L));
        assertFalse(result.expired(1100L));
        assertTrue(result.expired(1101L));
    }

    @Test
    void remainingSecondsCoverBoundaryTicksAndHideAtEndTick() {
        ScanClientState.Result result = result(1000L, 1100L);
        assertEquals(5, result.remainingSeconds(1000L));
        assertEquals(1, result.remainingSeconds(1099L));
        assertEquals(0, result.remainingSeconds(1100L));
        assertEquals(0, result.remainingSeconds(1105L));
        assertTrue(result.visibleAt(1099L));
        assertFalse(result.visibleAt(1100L));
    }

    @Test
    void serverEmptyIsDistinctFromClientSideFilteredResults() {
        ScanClientState.Result empty = new ScanClientState.Result(1, OVERWORLD, BlockPos.ZERO, 12,
                100, 1000L, 1100L, List.of(), 0);
        ScanClientState.Result filtered = new ScanClientState.Result(1, OVERWORLD, BlockPos.ZERO, 12,
                100, 1000L, 1100L, List.of(), 3);
        assertTrue(empty.serverEmpty());
        assertFalse(filtered.serverEmpty());
    }

    private static ScanClientState.Result result(long startTick, long endTick) {
        return new ScanClientState.Result(1, OVERWORLD, BlockPos.ZERO, 12, 100,
                startTick, endTick, List.of(BlockPos.ZERO));
    }
}
