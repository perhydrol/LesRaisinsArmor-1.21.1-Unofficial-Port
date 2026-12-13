package me.xjqsh.lesraisinsarmor.client.profile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderProfilerTest {
    private final List<ProfileReport> reports = new ArrayList<>();

    @AfterEach
    void tearDown() {
        RenderProfiler.resetForTest();
    }

    @Test
    void offPathDoesNotReadTheClock() {
        CountingClock clock = new CountingClock();
        RenderProfiler.setClockForTest(clock);
        RenderProfiler.setEnvironmentForTest(Map::of);
        RenderProfiler.setRenderModeForTest(() -> "full");

        assertFalse(RenderProfiler.isActive());
        assertEquals(0L, RenderProfiler.begin(ProfileSession.Probe.ARMOR_DRAW));
        RenderProfiler.end(ProfileSession.Probe.ARMOR_DRAW, 1L);
        RenderProfiler.onFramePre();
        RenderProfiler.onFramePost();
        RenderProfiler.markFirstSeen(new Object(), "lrarmor:test");
        RenderProfiler.recordVisibility(ProfileSession.Path.NORMAL, 0);
        RenderProfiler.recordEfPrepare();
        RenderProfiler.recordAnimationSkipped();
        RenderProfiler.recordRendererCreation();
        RenderProfiler.recordFailure();
        assertEquals(0L, RenderProfiler.status().remainingMillis() + clock.reads.get());

        assertEquals("off", RenderProfiler.status().phase());
        assertEquals(0L, clock.reads.get());
    }

    @Test
    void startStopWritesOnceAndAllowsANewSession() {
        RenderProfiler.setClockForTest(new CountingClock());
        RenderProfiler.setEnvironmentForTest(() -> Map.of("minecraft", "1.21.1"));
        RenderProfiler.setRenderModeForTest(() -> "full");
        RenderProfiler.setReportSinkForTest(this.reports::add);

        assertSame(RenderProfiler.StartResult.STARTED,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 60));
        assertSame(RenderProfiler.StartResult.BUSY,
                RenderProfiler.start(ProfileSession.Mode.DETAIL, 60));
        assertTrue(RenderProfiler.isActive());

        assertTrue(RenderProfiler.stop());
        assertTrue(RenderProfiler.isWriting());
        assertEquals(1, this.reports.size());
        assertSame(RenderProfiler.StartResult.WRITING,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 60));

        RenderProfiler.completeWrite();
        assertFalse(RenderProfiler.isWriting());
        assertSame(RenderProfiler.StartResult.STARTED,
                RenderProfiler.start(ProfileSession.Mode.COLD, 30));
        assertTrue(RenderProfiler.cancel());
        assertFalse(RenderProfiler.isActive());
        assertEquals(1, this.reports.size());
    }

    @Test
    void stoppingWithoutValidFramesIsExplicit() {
        RenderProfiler.setClockForTest(new CountingClock());
        RenderProfiler.setEnvironmentForTest(Map::of);
        RenderProfiler.setRenderModeForTest(() -> "full");
        RenderProfiler.setReportSinkForTest(this.reports::add);

        assertSame(RenderProfiler.StartResult.STARTED,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 60));
        assertTrue(RenderProfiler.stop());
        assertEquals(1, this.reports.size());
        assertEquals("manual_no_frames", this.reports.get(0).termination());
        RenderProfiler.completeWrite();
    }

    @Test
    void expiredWriterDoesNotBlockANewSessionForever() {
        MutableClock clock = new MutableClock();
        clock.now = 1_000_000_000L;
        RenderProfiler.setClockForTest(clock);
        RenderProfiler.setEnvironmentForTest(Map::of);
        RenderProfiler.setRenderModeForTest(() -> "full");
        RenderProfiler.setReportSinkForTest(this.reports::add);

        assertSame(RenderProfiler.StartResult.STARTED,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 60));
        assertTrue(RenderProfiler.stop());
        assertTrue(RenderProfiler.isWriting());

        clock.now += 61_000_000_000L;
        assertSame(RenderProfiler.StartResult.STARTED,
                RenderProfiler.start(ProfileSession.Mode.COLD, 30));
        assertTrue(RenderProfiler.cancel());
    }

    @Test
    void invalidDurationAndMissingSessionAreRejected() {
        RenderProfiler.setClockForTest(new CountingClock());
        assertSame(RenderProfiler.StartResult.INVALID_DURATION,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 4));
        assertSame(RenderProfiler.StartResult.INVALID_DURATION,
                RenderProfiler.start(ProfileSession.Mode.FRAME, 301));
        assertFalse(RenderProfiler.stop());
        assertFalse(RenderProfiler.cancel());
    }

    private static final class CountingClock implements RenderProfiler.NanoClock {
        private final AtomicLong reads = new AtomicLong();

        @Override
        public long nanoTime() {
            return this.reads.incrementAndGet();
        }
    }

    private static final class MutableClock implements RenderProfiler.NanoClock {
        private long now;

        @Override
        public long nanoTime() {
            return this.now;
        }
    }
}
