package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.ScanRequestTracker;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanRequestTrackerTest {
    @BeforeEach
    @AfterEach
    void reset() {
        ScanRequestTracker.resetForTest();
    }

    @Test
    void startedAndResultUseOneSessionAndDuplicatesAreRejected() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(7, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        assertTrue(ScanRequestTracker.isStarted());
        assertTrue(ScanRequestTracker.acceptsResult(7));
        ScanRequestTracker.finishResult(7, 102L);
        assertFalse(ScanRequestTracker.acceptsResult(7));
        assertEquals(7L, ScanRequestTracker.newestFinishedSession());
    }

    @Test
    void sessionlessDenialEndsOnlyTheUnstartedRequest() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.deniedFeedback(0, ScanFeedbackPayload.Reason.COOLDOWN, 101L);
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(ScanFeedbackPayload.Reason.COOLDOWN,
                ScanRequestTracker.feedback().reason());
    }

    @Test
    void lateSessionlessDenialDoesNotEndAnAcceptedJob() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(3, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        ScanRequestTracker.deniedFeedback(0, ScanFeedbackPayload.Reason.BUSY, 102L);
        assertTrue(ScanRequestTracker.hasPending());
        assertTrue(ScanRequestTracker.acceptsResult(3));
    }

    @Test
    void cancellationIsTerminalAndRejectsTheLateResult() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(4, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        ScanRequestTracker.cancelledFeedback(4, ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, 102L);
        assertFalse(ScanRequestTracker.hasPending());
        assertFalse(ScanRequestTracker.acceptsResult(4));
        assertEquals(4L, ScanRequestTracker.newestFinishedSession());
    }

    @Test
    void legacyTimeoutFreesTheKeyWithoutClaimingFailure() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.tick(100L + ScanRequestTracker.LEGACY_WAIT_TICKS + 1L);
        assertFalse(ScanRequestTracker.hasPending());
        assertNull(ScanRequestTracker.feedback());
    }

    @Test
    void startedTimeoutIsReportedAndLateResultIsRejected() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(9, "minecraft:overworld", "minecraft:overworld", 10, 101L);
        ScanRequestTracker.tick(112L);
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(ScanFeedbackPayload.Reason.TIMEOUT, ScanRequestTracker.feedback().reason());
        assertFalse(ScanRequestTracker.acceptsResult(9));
    }

    @Test
    void equipmentChangeCancelsAndBlocksTheOldResult() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(10, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        ScanRequestTracker.equipmentChanged(102L, "source/b");
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED,
                ScanRequestTracker.feedback().reason());
        assertFalse(ScanRequestTracker.acceptsResult(10));
    }

    @Test
    void repeatedClicksAreMergedWhilePending() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        assertFalse(ScanRequestTracker.beginRequest(101L, "source/a"));
    }

    @Test
    void localIncompatibilityMessageExpires() {
        ScanRequestTracker.localFeedback(ScanFeedbackPayload.Reason.INCOMPATIBLE, 100L);
        ScanRequestTracker.tick(101L);
        assertEquals(ScanFeedbackPayload.Reason.INCOMPATIBLE,
                ScanRequestTracker.feedback().reason());
        ScanRequestTracker.tick(100L + ScanRequestTracker.FEEDBACK_TICKS + 1L);
        assertNull(ScanRequestTracker.feedback());
    }

    @Test
    void clearTransientKeepsTheFinishedSessionWatermark() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a"));
        ScanRequestTracker.acceptedFeedback(11, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        assertTrue(ScanRequestTracker.acceptsResult(11));
        ScanRequestTracker.finishResult(11, 102L);
        ScanRequestTracker.clearTransient(103L);
        assertFalse(ScanRequestTracker.acceptsResult(11));
        assertTrue(ScanRequestTracker.beginRequest(104L, "source/a"));
        assertTrue(ScanRequestTracker.acceptsResult(12));
    }

    @Test
    void feedbackPeersRequireTheMatchingStartedPacket() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        assertFalse(ScanRequestTracker.acceptsResult(5));
        ScanRequestTracker.acceptedFeedback(5, "minecraft:overworld", "minecraft:overworld", 20, 101L);
        assertTrue(ScanRequestTracker.acceptsResult(5));
        assertFalse(ScanRequestTracker.acceptsResult(4));
    }

    @Test
    void lateStartedForAFinishedSessionDoesNotReplaceANewRequest() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(7, "minecraft:overworld", "minecraft:overworld", 20, 101L);
        ScanRequestTracker.cancelledFeedback(7, ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, 102L);
        assertTrue(ScanRequestTracker.beginRequest(103L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(7, "minecraft:overworld", "minecraft:overworld", 600, 104L);
        assertTrue(ScanRequestTracker.hasPending());
        assertFalse(ScanRequestTracker.isStarted());
        assertFalse(ScanRequestTracker.acceptsResult(7));
    }

    @Test
    void lateCancellationForAFinishedSessionDoesNotCloseANewRequest() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(8, "minecraft:overworld", "minecraft:overworld", 20, 101L);
        ScanRequestTracker.cancelledFeedback(8, ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, 102L);
        assertTrue(ScanRequestTracker.beginRequest(103L, "source/a", true));
        ScanRequestTracker.cancelledFeedback(8, ScanFeedbackPayload.Reason.TIMEOUT, 104L);
        assertTrue(ScanRequestTracker.hasPending());
        assertFalse(ScanRequestTracker.isStarted());
        assertEquals(8L, ScanRequestTracker.newestFinishedSession());
    }

    @Test
    void lateResultForAFinishedSessionIsRejectedDuringANewRequest() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(9, "minecraft:overworld", "minecraft:overworld", 20, 101L);
        ScanRequestTracker.cancelledFeedback(9, ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, 102L);
        assertTrue(ScanRequestTracker.beginRequest(103L, "source/a", true));
        assertFalse(ScanRequestTracker.acceptsResult(9));
    }

    @Test
    void sessionlessDenialWithoutAPendingRequestIsIgnored() {
        ScanRequestTracker.deniedFeedback(0, ScanFeedbackPayload.Reason.BUSY, 100L);
        assertNull(ScanRequestTracker.feedback());
        assertTrue(ScanRequestTracker.beginRequest(101L, "source/a", true));
        ScanRequestTracker.deniedFeedback(0, ScanFeedbackPayload.Reason.BUSY, 102L);
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(ScanFeedbackPayload.Reason.BUSY, ScanRequestTracker.feedback().reason());
    }

    @Test
    void duplicateStartedDoesNotExtendTheDeadline() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(10, "minecraft:overworld", "minecraft:overworld", 20, 101L);
        ScanRequestTracker.acceptedFeedback(10, "minecraft:overworld", "minecraft:overworld", 600, 110L);
        ScanRequestTracker.tick(122L);
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(ScanFeedbackPayload.Reason.TIMEOUT, ScanRequestTracker.feedback().reason());
    }

    @Test
    void cancellationWithoutPendingOnlyAdvancesTheWatermark() {
        ScanRequestTracker.cancelledFeedback(12, ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, 100L);
        assertEquals(12L, ScanRequestTracker.newestFinishedSession());
        assertNull(ScanRequestTracker.feedback());
        assertTrue(ScanRequestTracker.beginRequest(101L, "source/a", true));
        assertFalse(ScanRequestTracker.acceptsResult(12));
    }

    @Test
    void duplicateStartedAndResultAfterClearingAnAcceptedRequestDoNotReopenIt() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(5, "minecraft:overworld", "minecraft:overworld", 600, 101L);
        assertTrue(ScanRequestTracker.acceptsResult(5));
        ScanRequestTracker.clearTransient(102L);
        ScanRequestTracker.acceptedFeedback(5, "minecraft:overworld", "minecraft:overworld", 600, 103L);
        assertFalse(ScanRequestTracker.hasPending());
        assertFalse(ScanRequestTracker.isStarted());
        assertFalse(ScanRequestTracker.acceptsResult(5));
        ScanRequestTracker.finishResult(5, 104L);
        assertFalse(ScanRequestTracker.hasPending());
        assertEquals(5L, ScanRequestTracker.newestFinishedSession());
    }

    @Test
    void lateStartedAndResultAfterClearingAnUnstartedRequestStayIgnored() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.clearTransient(101L);
        ScanRequestTracker.acceptedFeedback(1, "minecraft:overworld", "minecraft:overworld", 600, 102L);
        assertFalse(ScanRequestTracker.hasPending());
        assertFalse(ScanRequestTracker.isStarted());
        assertFalse(ScanRequestTracker.acceptsResult(1));
        ScanRequestTracker.finishResult(1, 103L);
        assertEquals(1L, ScanRequestTracker.newestFinishedSession());
    }

    @Test
    void lateStartedAfterClearingAnUnnumberedRequestCanAttachToAnImmediateResend() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", true));
        ScanRequestTracker.clearTransient(101L);
        assertTrue(ScanRequestTracker.beginRequest(102L, "source/a", true));
        ScanRequestTracker.acceptedFeedback(1, "minecraft:overworld", "minecraft:overworld", 600, 103L);
        assertTrue(ScanRequestTracker.hasPending());
        assertTrue(ScanRequestTracker.isStarted());
        assertTrue(ScanRequestTracker.acceptsResult(1));
    }

    @Test
    void legacyConnectionAfterClearAcceptsOnlyOneUnsolicitedResultForTheNewRequest() {
        assertTrue(ScanRequestTracker.beginRequest(100L, "source/a", false));
        ScanRequestTracker.clearTransient(101L);
        assertTrue(ScanRequestTracker.beginRequest(102L, "source/a", false));
        assertTrue(ScanRequestTracker.acceptsResult(2));
        ScanRequestTracker.finishResult(2, 103L);
        assertFalse(ScanRequestTracker.acceptsResult(2));
        assertFalse(ScanRequestTracker.acceptsResult(1));
    }
}
