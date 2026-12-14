package me.xjqsh.lesraisinsarmor.client.profile;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorRenderMode;
import net.neoforged.neoforge.client.ClientCommandHandler;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Independent client render profiler entry point.
 * <p>
 * The off state is a single static field read. No clock read, label allocation, collection update or
 * background task happens while no session is active. Rendering code may call the measurement
 * helpers unconditionally; they do nothing unless a session is collecting.
 */
public final class RenderProfiler {
    public static final int MIN_SECONDS = 5;
    public static final int MAX_SECONDS = 300;
    public static final int WARMUP_SECONDS = 10;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final long WRITING_TIMEOUT_NANOS = 60_000_000_000L;

    private static NanoClock clock = System::nanoTime;
    private static Supplier<Map<String, String>> environment = ProfileReporter::environment;
    private static Supplier<String> renderMode = () -> ArmorRenderMode.current().id();
    private static Consumer<ProfileReport> reportSink = ProfileReporter::submit;

    private static ProfileSession session;
    private static boolean writing;
    private static long writingStartedNanos;
    private static long failureLogCounter;

    private RenderProfiler() {
    }

    public enum StartResult {
        STARTED,
        BUSY,
        WRITING,
        INVALID_DURATION
    }

    public record Status(String phase, String mode, long remainingMillis, int frames,
            long failures) {
    }

    public static boolean isActive() {
        return session != null;
    }

    public static boolean isWriting() {
        return writing;
    }

    public static boolean isColdActive() {
        ProfileSession current = session;
        return current != null && current.isCold();
    }

    public static StartResult start(ProfileSession.Mode mode, int seconds) {
        if (session != null) {
            return StartResult.BUSY;
        }
        if (clearExpiredWriting()) {
            return StartResult.WRITING;
        }
        if (seconds < MIN_SECONDS || seconds > MAX_SECONDS) {
            return StartResult.INVALID_DURATION;
        }
        long warmup = mode == ProfileSession.Mode.COLD ? 0L : WARMUP_SECONDS * 1_000_000_000L;
        session = new ProfileSession(mode, warmup, seconds * 1_000_000_000L,
                ProfileSession.DEFAULT_MAX_FRAMES, ProfileSession.DEFAULT_MAX_SAMPLES,
                ProfileSession.DEFAULT_MAX_FIRST_SEEN);
        writing = false;
        return StartResult.STARTED;
    }

    public static Status status() {
        if (clearExpiredWriting()) {
            return new Status("writing", null, 0L, 0, 0L);
        }
        ProfileSession current = session;
        if (current == null) {
            return new Status("off", null, 0L, 0, 0L);
        }
        ProfileSession.Status status = current.status(clock.nanoTime());
        return new Status(status.phase().name().toLowerCase(java.util.Locale.ROOT),
                status.mode().id(), status.remainingNanos() / 1_000_000L, status.frames(),
                status.failures());
    }

    public static boolean stop() {
        return finish("manual", clock.nanoTime());
    }

    public static boolean cancel() {
        if (session == null) {
            return false;
        }
        session = null;
        return true;
    }

    public static void onFramePre() {
        ProfileSession current = session;
        if (current == null) {
            return;
        }
        long start = clock.nanoTime();
        try {
            boolean warmingUp = current.phase() == ProfileSession.Phase.WARMUP;
            boolean expired = current.onFramePre(start);
            current.recordSelf(clock.nanoTime() - start);
            if (warmingUp && current.phase() == ProfileSession.Phase.RECORDING
                    && Boolean.getBoolean("lrarmor.profile.spark")) {
                startSpark((int) ((current.deadlineNanos() - start) / 1_000_000_000L));
            }
            if (expired) {
                finish("auto", current.deadlineNanos());
            }
        } catch (RuntimeException exception) {
            recordProbeFailure(exception);
        }
    }

    private static void startSpark(int seconds) {
        if (seconds <= 10) {
            LesRaisinsArmor.LOGGER.warn("Skipping spark: timeout must exceed 10 seconds");
            return;
        }
        // Dispatch locally only. A missing client command must never reach a remote server.
        try {
            ClientCommandHandler.getDispatcher().execute(
                    "sparkc profiler start --save-to-file --timeout " + seconds,
                    ClientCommandHandler.getSource());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException | RuntimeException exception) {
            LesRaisinsArmor.LOGGER.warn("Could not request spark capture, continuing render profile", exception);
        }
    }

    public static void onFramePost() {
        ProfileSession current = session;
        if (current == null) {
            return;
        }
        long start = clock.nanoTime();
        try {
            current.onFramePost(start);
        } catch (RuntimeException exception) {
            recordProbeFailure(exception);
        }
    }

    public static void onDisconnect() {
        finish("disconnect", clock.nanoTime());
    }

    public static void onResourceReload() {
        finish("resource_reload", clock.nanoTime());
    }

    /**
     * Starts timing a probe when detail sampling selects this call. In frame mode, or while off,
     * this returns {@code 0} without reading the clock.
     */
    public static long begin(ProfileSession.Probe probe) {
        ProfileSession current = session;
        if (current == null || !current.shouldTime(probe)) {
            return 0L;
        }
        return clock.nanoTime();
    }

    public static void end(ProfileSession.Probe probe, long startNanos) {
        if (startNanos == 0L) {
            return;
        }
        ProfileSession current = session;
        if (current != null) {
            current.recordSample(probe, startNanos, clock.nanoTime());
        }
    }

    public static void recordVisibility(ProfileSession.Path path, int mask) {
        ProfileSession current = session;
        if (current != null) {
            current.recordVisibility(path, mask);
        }
    }

    public static void recordEfPrepare() {
        ProfileSession current = session;
        if (current != null) {
            current.recordEfPrepare();
        }
    }

    public static void recordAnimationSkipped() {
        ProfileSession current = session;
        if (current != null) {
            current.recordAnimationSkipped();
        }
    }

    public static void recordRendererCreation() {
        ProfileSession current = session;
        if (current != null) {
            current.recordRendererCreation();
        }
    }

    public static void recordOreColor(boolean hit, boolean rebuilt, int samples) {
        ProfileSession current = session;
        if (current != null) {
            current.recordOreColor(hit, rebuilt, samples);
        }
    }

    public static void recordScanReceived(int blocks, int bytes) {
        ProfileSession current = session;
        if (current != null) {
            current.recordScanReceived(blocks, bytes);
        }
    }

    public static void recordScanGeometry(int blocks, int vertices) {
        ProfileSession current = session;
        if (current != null) {
            current.recordScanGeometry(blocks, vertices);
        }
    }

    /**
     * Records one scan pass. Shadow skips are kept separate and are never added to main-frame
     * submission or timing statistics.
     */
    public static void recordScanRender(boolean shadowPass, boolean surfaces, boolean outlines) {
        ProfileSession current = session;
        if (current != null) {
            current.recordScanRender(shadowPass, surfaces, outlines);
        }
    }

    public static void recordEquipmentView(boolean rebuilt) {
        ProfileSession current = session;
        if (current != null) {
            current.recordEquipmentView(rebuilt);
        }
    }

    public static void recordHudLayout() {
        ProfileSession current = session;
        if (current != null) {
            current.recordHudLayout();
        }
    }

    public static void recordHudText() {
        ProfileSession current = session;
        if (current != null) {
            current.recordHudText();
        }
    }

    public static void recordHudDraw() {
        ProfileSession current = session;
        if (current != null) {
            current.recordHudDraw();
        }
    }

    public static void recordTooltipStatic() {
        ProfileSession current = session;
        if (current != null) {
            current.recordTooltipStatic();
        }
    }

    public static void recordViewerCatalog(int records, int pluginPairs, int duplicates) {
        ProfileSession current = session;
        if (current != null) {
            current.recordViewerCatalog(records, pluginPairs, duplicates);
        }
    }

    public static void markFirstSeen(Object itemKey, String itemName) {
        ProfileSession current = session;
        if (current != null) {
            current.recordFirstSeen(itemKey, itemName, clock.nanoTime());
        }
    }

    public static void recordFailure() {
        ProfileSession current = session;
        if (current != null) {
            current.recordFailure();
        }
    }

    /**
     * Called by the reporter on the client thread after an asynchronous write finishes.
     */
    public static void completeWrite() {
        writing = false;
        writingStartedNanos = 0L;
    }

    private static boolean finish(String termination, long now) {
        ProfileSession current = session;
        if (current == null) {
            return false;
        }
        session = null;
        try {
            current.stop(now);
            String effectiveTermination = current.frameCount() == 0
                    ? termination + "_no_frames"
                    : termination;
            ProfileReport report = current.report(effectiveTermination, now,
                    OffsetDateTime.now().format(TIME_FORMAT), environment.get(), renderMode.get());
            writing = true;
            writingStartedNanos = clock.nanoTime();
            reportSink.accept(report);
        } catch (RuntimeException exception) {
            writing = false;
            writingStartedNanos = 0L;
            LesRaisinsArmor.LOGGER.warn("Failed to finish render profile session", exception);
        }
        return true;
    }

    /**
     * A write task normally calls {@link #completeWrite()} on the client thread. If the client is
     * shutting down or the completion task is lost, expire the state so a later session is not
     * blocked forever.
     *
     * @return true while a non-expired write is in progress
     */
    private static boolean clearExpiredWriting() {
        if (!writing) {
            return false;
        }
        long now = clock.nanoTime();
        if (now - writingStartedNanos <= WRITING_TIMEOUT_NANOS) {
            return true;
        }
        writing = false;
        writingStartedNanos = 0L;
        LesRaisinsArmor.LOGGER.warn(
                "Render profile report writing timed out; allowing a new session");
        return false;
    }

    private static void recordProbeFailure(RuntimeException exception) {
        ProfileSession current = session;
        if (current != null) {
            current.recordFailure();
        }
        if ((failureLogCounter++ & 63L) == 0L) {
            LesRaisinsArmor.LOGGER.warn("Render profiler collection error", exception);
        }
    }

    static void setClockForTest(NanoClock testClock) {
        clock = testClock;
    }

    static void setEnvironmentForTest(Supplier<Map<String, String>> supplier) {
        environment = supplier;
    }

    static void setRenderModeForTest(Supplier<String> supplier) {
        renderMode = supplier;
    }

    static void setReportSinkForTest(Consumer<ProfileReport> sink) {
        reportSink = sink;
    }

    static void resetForTest() {
        session = null;
        writing = false;
        writingStartedNanos = 0L;
        clock = System::nanoTime;
        environment = ProfileReporter::environment;
        renderMode = () -> ArmorRenderMode.current().id();
        reportSink = ProfileReporter::submit;
        failureLogCounter = 0L;
    }

    interface NanoClock {
        long nanoTime();
    }
}
