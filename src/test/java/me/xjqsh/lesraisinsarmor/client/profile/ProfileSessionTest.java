package me.xjqsh.lesraisinsarmor.client.profile;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileSessionTest {
    private static final long SECOND = 1_000_000_000L;

    private static ProfileSession session(ProfileSession.Mode mode, int warmupSeconds,
            int durationSeconds, int maxFrames, int maxSamples) {
        return new ProfileSession(mode, warmupSeconds * SECOND, durationSeconds * SECOND, maxFrames,
                maxSamples, 16);
    }

    private static ProfileReport report(ProfileSession session, String reason, long now) {
        session.stop(now);
        return session.report(reason, now, "now", Map.of("minecraft", "1.21.1"), "full");
    }

    @Test
    void coldStartsOnTheFirstFrameBoundary() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 10, 100, 100);
        session.onFramePre(SECOND);
        assertEquals(ProfileSession.Phase.RECORDING, session.phase());
        session.onFramePost(SECOND + 10_000_000L);

        ProfileReport report = report(session, "manual", SECOND + 20_000_000L);
        assertEquals(1, report.frameCount());
        assertEquals(0, report.frameIntervalMs().samples());
        assertEquals(1, report.frameRenderMs().samples());
    }

    @Test
    void warmupStartsRecordingAfterTheWarmupBoundary() {
        ProfileSession session = session(ProfileSession.Mode.FRAME, 10, 5, 100, 100);
        session.onFramePre(0L);
        session.onFramePre(5 * SECOND);
        assertEquals(ProfileSession.Phase.WARMUP, session.phase());

        session.onFramePre(10 * SECOND);
        assertEquals(ProfileSession.Phase.RECORDING, session.phase());
        session.onFramePost(10 * SECOND + 5_000_000L);

        ProfileReport report = report(session, "manual", 11 * SECOND);
        assertEquals(1, report.frameCount());
        assertTrue(report.effectiveSeconds() > 0.0);
    }

    @Test
    void missingPostMarksAnIncompleteFrame() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 10, 100, 100);
        session.onFramePre(SECOND);
        session.onFramePost(SECOND + 1_000_000L);
        session.onFramePre(2 * SECOND);
        session.onFramePre(2 * SECOND + 10_000_000L);
        session.onFramePost(2 * SECOND + 20_000_000L);

        ProfileReport report = report(session, "manual", 3 * SECOND);
        assertEquals(1, report.incompleteFrames());
        assertEquals(2, report.frameCount());
    }

    @Test
    void autoStopUsesTheDeadlineAndKeepsCompletedFrames() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 5, 100, 100);
        session.onFramePre(SECOND);
        session.onFramePost(SECOND + 1_000_000L);
        assertTrue(session.onFramePre(6 * SECOND));

        ProfileReport report = report(session, "auto", session.deadlineNanos());
        assertEquals(1, report.frameCount());
        assertEquals(5, report.requestedSeconds());
    }

    @Test
    void overflowDropsFramesInsteadOfGrowing() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 10, 2, 100);
        long now = SECOND;
        for (int i = 0; i < 5; i++) {
            session.onFramePre(now);
            session.onFramePost(now + 1_000_000L);
            now += 10_000_000L;
        }

        ProfileReport report = report(session, "manual", now);
        assertEquals(2, report.frameCount());
        assertEquals(3, report.droppedFrames());
    }

    @Test
    void detailSamplingRotatesWithinSixteenCallBlocks() {
        ProfileSession session = session(ProfileSession.Mode.DETAIL, 0, 30, 100, 1);
        session.onFramePre(SECOND);
        session.onFramePost(SECOND + 1_000_000L);

        int sampled = 0;
        for (int i = 0; i < 40; i++) {
            if (session.shouldTime(ProfileSession.Probe.ARMOR_DRAW)) {
                sampled++;
                session.recordSample(ProfileSession.Probe.ARMOR_DRAW, 10L, 20L);
            }
        }

        ProfileReport report = report(session, "manual", 2 * SECOND);
        ProfileStats stats = report.metrics().get("armor_draw_us");
        assertEquals(40, stats.calls());
        assertEquals(1, stats.samples());
        assertEquals(3, sampled);
        assertEquals(2, stats.droppedSamples());
    }

    @Test
    void firstSeenIsOnlyCollectedInColdMode() {
        ProfileSession cold = session(ProfileSession.Mode.COLD, 0, 10, 100, 100);
        cold.onFramePre(SECOND);
        cold.recordFirstSeen("item", "lrarmor:medical_helmet", SECOND + 5_000_000L);
        ProfileReport coldReport = report(cold, "manual", 2 * SECOND);
        assertEquals(1, coldReport.firstSeen().size());
        assertEquals(5.0, coldReport.firstSeen().get(0).relativeMs());

        ProfileSession frame = session(ProfileSession.Mode.FRAME, 0, 10, 100, 100);
        frame.onFramePre(SECOND);
        frame.recordFirstSeen("item", "lrarmor:medical_helmet", SECOND + 5_000_000L);
        ProfileReport frameReport = report(frame, "manual", 2 * SECOND);
        assertTrue(frameReport.firstSeen().isEmpty());
    }

    @Test
    void frameCounterColumnsMatchReportFields() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 10, 100, 100);
        session.onFramePre(SECOND);
        session.shouldTime(ProfileSession.Probe.ARMOR_DRAW);
        session.shouldTime(ProfileSession.Probe.ANIMATION);
        session.shouldTime(ProfileSession.Probe.EF_PREPARE);
        session.recordAnimationSkipped();
        session.onFramePost(SECOND + 1_000_000L);

        ProfileReport report = report(session, "manual", 2 * SECOND);
        assertEquals(1, report.armorDrawCalls()[0]);
        assertEquals(1, report.efPrepareCalls()[0]);
        assertEquals(1, report.animationCalls()[0]);
        assertEquals(1, report.animationSkippedCalls()[0]);
    }

    @Test
    void scanShadowSkipsAreNotCountedAsMainSubmissions() {
        ProfileSession session = session(ProfileSession.Mode.COLD, 0, 10, 100, 100);
        session.onFramePre(SECOND);
        session.recordScanRender(true, false, false);
        session.recordScanRender(false, false, true);
        session.recordScanRender(false, true, true);
        session.onFramePost(SECOND + 1_000_000L);

        ProfileReport report = report(session, "manual", 2 * SECOND);
        assertEquals(1, report.counters().scanShadowSkips());
        assertEquals(2, report.counters().scanMainSubmissions());
        assertEquals(1, report.counters().scanSurfaceSubmissions());
        assertEquals(2, report.counters().scanOutlineSubmissions());
    }

    @Test
    void noSamplesStillProducesAnUnavailableMetric() {
        ProfileSession session = session(ProfileSession.Mode.DETAIL, 0, 10, 100, 10);
        session.onFramePre(SECOND);
        session.onFramePost(SECOND + 1_000_000L);
        ProfileReport report = report(session, "manual", 2 * SECOND);

        ProfileStats stats = report.metrics().get("animation_us");
        assertFalse(stats.available());
        assertTrue(Double.isNaN(stats.p50()));
        assertEquals(0, stats.samples());
    }
}
