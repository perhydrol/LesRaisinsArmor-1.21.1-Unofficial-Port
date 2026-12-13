package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import org.jetbrains.annotations.Nullable;

/**
 * Client request lifecycle for one scan. It is deliberately separate from the scan result display
 * and from equipment cooldowns. A started feedback installs the server session and deadline, while
 * an old server without feedback uses a short local wait and the original result packet.
 *
 * <p>Sessions are monotonic and terminal sessions advance a per-connection watermark. A started,
 * cancelled or result packet at or below that watermark can never reopen a new request. When the
 * feedback channel is present, results are only accepted after the matching started packet; the
 * unsolicited path exists solely for legacy peers.</p>
 */
public final class ScanRequestTracker {
    public static final int LOCAL_STARTED_WAIT_TICKS = 600;
    public static final int LEGACY_WAIT_TICKS = 60;
    public static final int FEEDBACK_TICKS = 60;
    public static final int TIMEOUT_FEEDBACK_TICKS = 40;

    private static long activeSession = -1L;
    private static long newestFinishedSession = -1L;
    private static long deadlineTick;
    private static boolean started;
    private static boolean allowUnsolicitedResult;
    @Nullable
    private static String requestedSourceKey;
    @Nullable
    private static Feedback feedback;

    private ScanRequestTracker() {
    }

    /** Legacy entry point used by callers that do not know whether feedback is available. */
    public static boolean beginRequest(long now, @Nullable String sourceKey) {
        return beginRequest(now, sourceKey, false);
    }

    /**
     * @param expectStarted true when the connection registered the feedback channel. Such a peer
     *                      must receive the matching started packet before a result is trusted.
     */
    public static boolean beginRequest(long now, @Nullable String sourceKey, boolean expectStarted) {
        if (hasPending()) {
            return false;
        }
        activeSession = 0L;
        deadlineTick = now + LEGACY_WAIT_TICKS;
        started = false;
        allowUnsolicitedResult = !expectStarted;
        requestedSourceKey = sourceKey;
        feedback = null;
        return true;
    }

    public static boolean hasPending() {
        return activeSession >= 0L;
    }

    public static boolean isStarted() {
        return activeSession > 0L && started;
    }

    public static long activeSession() {
        return activeSession;
    }

    public static long newestFinishedSession() {
        return newestFinishedSession;
    }

    @Nullable
    public static Feedback feedback() {
        return feedback;
    }

    public static void acceptedFeedback(int session, String localDimension, String startedDimension,
            int waitTicks, long now) {
        if (session < 1) {
            return;
        }
        boolean current = activeSession == session;
        boolean fresh = activeSession == 0L && session > newestFinishedSession;
        if (!current && !fresh) {
            return;
        }
        // A duplicate started packet must not extend the deadline of an accepted job.
        if (current && started) {
            return;
        }
        if (!localDimension.equals(startedDimension)) {
            finishSession(session, now);
            feedback = new Feedback(ScanFeedbackPayload.Reason.DIMENSION, now + FEEDBACK_TICKS);
            return;
        }
        activeSession = session;
        started = true;
        deadlineTick = now + Math.max(1, Math.min(waitTicks, LOCAL_STARTED_WAIT_TICKS));
        allowUnsolicitedResult = false;
    }

    public static void deniedFeedback(int session, ScanFeedbackPayload.Reason reason, long now) {
        if (reason == null || reason == ScanFeedbackPayload.Reason.NONE) {
            return;
        }
        if (session > 0) {
            if (activeSession == session) {
                finishSession(session, now);
                feedback = new Feedback(reason, now + FEEDBACK_TICKS);
            }
            return;
        }
        // A session-less denial only belongs to the request that is still waiting for started.
        if (activeSession != 0L) {
            return;
        }
        finishSession(0L, now);
        feedback = new Feedback(reason, now + FEEDBACK_TICKS);
    }

    public static void cancelledFeedback(int session, ScanFeedbackPayload.Reason reason, long now) {
        if (session < 1 || reason == null || reason == ScanFeedbackPayload.Reason.NONE) {
            return;
        }
        if (session <= newestFinishedSession) {
            return;
        }
        if (activeSession == session || activeSession == 0L) {
            finishSession(session, now);
            feedback = new Feedback(reason, now + FEEDBACK_TICKS);
            return;
        }
        // A terminal packet without a pending request is only useful as a replay watermark.
        newestFinishedSession = session;
    }

    /**
     * Consumes the result session. Feedback-capable peers require the matching started packet.
     * Legacy peers accept one unsolicited result for the current request, but never a session at
     * or below the terminal watermark.
     */
    public static boolean acceptsResult(long session) {
        if (session < 1) {
            return false;
        }
        if (activeSession == session) {
            return started;
        }
        if (activeSession == 0L) {
            return allowUnsolicitedResult && session > newestFinishedSession;
        }
        return false;
    }

    public static void finishResult(long session, long now) {
        if (activeSession == session || (activeSession == 0L && allowUnsolicitedResult)) {
            finishSession(session, now);
        } else if (session > newestFinishedSession) {
            newestFinishedSession = session;
        }
    }

    /** Local-only compatibility message; the server never saw a request. */
    public static void localFeedback(ScanFeedbackPayload.Reason reason, long now) {
        if (reason != null && reason != ScanFeedbackPayload.Reason.NONE) {
            feedback = new Feedback(reason, now + FEEDBACK_TICKS);
        }
    }

    public static void equipmentChanged(long now, @Nullable String currentSourceKey) {
        if (!hasPending()) {
            return;
        }
        boolean sourceChanged = requestedSourceKey != null && currentSourceKey != null
                && !requestedSourceKey.equals(currentSourceKey);
        boolean sourceLost = currentSourceKey == null;
        if (!sourceChanged && !sourceLost) {
            return;
        }
        finishSession(activeSession, now);
        feedback = new Feedback(ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED, now + FEEDBACK_TICKS);
    }

    public static void clearTransient(long now) {
        if (hasPending()) {
            finishSession(activeSession, now);
        }
        allowUnsolicitedResult = false;
        requestedSourceKey = null;
        feedback = null;
    }

    public static void tick(long now) {
        if (hasPending()) {
            if (now >= deadlineTick) {
                long session = activeSession;
                boolean wasStarted = started;
                boolean legacy = allowUnsolicitedResult;
                finishSession(session, now);
                if (wasStarted || !legacy) {
                    feedback = new Feedback(ScanFeedbackPayload.Reason.TIMEOUT,
                            now + TIMEOUT_FEEDBACK_TICKS);
                }
                // Legacy timeout: fade the wait, keep the key usable and wait for a fresh request.
            }
        }
        if (feedback != null && now >= feedback.untilTick()) {
            feedback = null;
        }
    }

    public static void resetConnection() {
        activeSession = -1L;
        newestFinishedSession = -1L;
        deadlineTick = 0L;
        started = false;
        allowUnsolicitedResult = false;
        requestedSourceKey = null;
        feedback = null;
    }

    /** Keeps the display watermark while a result is cleared by expiry or equipment loss. */
    public static void clearDisplayState() {
        activeSession = -1L;
        started = false;
        allowUnsolicitedResult = false;
        requestedSourceKey = null;
        feedback = null;
    }

    public static void resetForTest() {
        resetConnection();
    }

    private static void finishSession(long session, long now) {
        if (session > newestFinishedSession) {
            newestFinishedSession = session;
        }
        activeSession = -1L;
        started = false;
        allowUnsolicitedResult = false;
        requestedSourceKey = null;
        deadlineTick = now;
    }

    public record Feedback(ScanFeedbackPayload.Reason reason, long untilTick) {
    }
}
