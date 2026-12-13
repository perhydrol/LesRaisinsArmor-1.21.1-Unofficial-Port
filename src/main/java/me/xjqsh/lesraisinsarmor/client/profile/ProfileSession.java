package me.xjqsh.lesraisinsarmor.client.profile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-thread-only collection state. It owns bounded primitive buffers and never retains item
 * stacks, entities, levels or models. The static entry point {@link RenderProfiler} gates all calls
 * before this class is touched.
 */
public final class ProfileSession {
    static final int DEFAULT_MAX_FRAMES = 120_000;
    static final int DEFAULT_MAX_SAMPLES = 8_192;
    static final int DEFAULT_MAX_FIRST_SEEN = 256;
    static final int SAMPLE_PERIOD = 16;

    public enum Mode {
        FRAME("frame"),
        DETAIL("detail"),
        COLD("cold");

        private final String id;

        Mode(String id) {
            this.id = id;
        }

        public String id() {
            return this.id;
        }
    }

    public enum Phase {
        WARMUP,
        RECORDING,
        STOPPED
    }

    public enum Probe {
        VISIBILITY_RESOLVE_NORMAL(0),
        VISIBILITY_RESOLVE_EPICFIGHT(1),
        VISIBILITY_APPLY(-1),
        VISIBILITY_RESTORE(-1),
        ARMOR_DRAW(2),
        ANIMATION(3),
        EF_PREPARE(4),
        RENDERER_CREATE(-1),
        ORE_COLOR_EXTRACT(-1),
        ORE_COLOR_CLUSTER(-1),
        SCAN_GEOMETRY_BUILD(-1),
        SCAN_RENDER_SUBMIT(-1),
        EQUIPMENT_VIEW_REBUILD(-1),
        HUD_LAYOUT(-1),
        HUD_DRAW(-1),
        HUD_TEXT_UPDATE(-1),
        TOOLTIP_STATIC(-1),
        VIEWER_CATALOG_BUILD(-1),
        PROFILE_SELF(-1);

        private final int frameColumn;

        Probe(int frameColumn) {
            this.frameColumn = frameColumn;
        }
    }

    public enum Path {
        NORMAL,
        EPICFIGHT
    }

    private static final int FRAME_COLUMNS = 6;

    private final Mode mode;
    private final long warmupNanos;
    private final long durationNanos;
    private final int maxFrames;
    private final int maxSamples;
    private final int maxFirstSeen;

    private final long[] frameTimeNanos;
    private final long[] frameIntervalNanos;
    private final long[] frameRenderNanos;
    private final int[][] frameCounters;

    private final Metric[] metrics = new Metric[Probe.values().length];
    private final Map<Object, FirstSighting> firstSeen = new HashMap<>();

    private Phase phase = Phase.WARMUP;
    private boolean warmupStarted;
    private long warmupFirstFrameNanos;
    private long recordStartNanos;
    private long stopNanos;
    private long lastFramePreNanos;
    private long currentFramePreNanos;
    private int frameCount;
    private int frameSlot = -1;
    private boolean frameOpen;

    private int incompleteFrames;
    private int droppedFrames;
    private int firstSeenDropped;
    private long failures;

    private long visibilityNormalCalls;
    private long visibilityEpicFightCalls;
    private long visibilityMatched;
    private long visibilityEmpty;
    private long efPrepareCalls;
    private long animationSkipped;
    private long rendererCreations;
    private long oreColorCacheHits;
    private long oreColorCacheMisses;
    private long oreColorRebuilt;
    private long oreColorSamples;
    private long scanResultsReceived;
    private long scanBlocksReceived;
    private long scanResultBytes;
    private long scanGeometryBlocks;
    private long scanGeometryVertices;
    private long scanMainSubmissions;
    private long scanShadowSkips;
    private long scanSurfaceSubmissions;
    private long scanOutlineSubmissions;
    private long equipmentViewRebuilds;
    private long equipmentViewCacheHits;
    private long hudLayoutBuilds;
    private long hudTextUpdates;
    private long hudDraws;
    private long tooltipStaticBuilds;
    private long viewerCatalogBuilds;
    private long viewerCatalogRecords;
    private long viewerPluginPairs;
    private long viewerDuplicateIds;

    ProfileSession(Mode mode, long warmupNanos, long durationNanos, int maxFrames, int maxSamples,
            int maxFirstSeen) {
        this.mode = mode;
        this.warmupNanos = Math.max(0, warmupNanos);
        this.durationNanos = Math.max(0, durationNanos);
        this.maxFrames = Math.max(1, maxFrames);
        this.maxSamples = Math.max(1, maxSamples);
        this.maxFirstSeen = Math.max(1, maxFirstSeen);
        this.frameTimeNanos = new long[this.maxFrames];
        this.frameIntervalNanos = new long[this.maxFrames];
        this.frameRenderNanos = new long[this.maxFrames];
        this.frameCounters = new int[FRAME_COLUMNS][this.maxFrames];
        for (Probe probe : Probe.values()) {
            this.metrics[probe.ordinal()] = new Metric(this.maxSamples);
        }
    }

    Mode mode() {
        return this.mode;
    }

    boolean isCold() {
        return this.mode == Mode.COLD;
    }

    Phase phase() {
        return this.phase;
    }

    int frameCount() {
        return this.frameCount;
    }

    /**
     * Counts one call and decides whether the caller should read the clock and time the operation.
     * The sample position rotates per 16-call block so that a fixed equipment slot is not always
     * sampled.
     */
    boolean shouldTime(Probe probe) {
        if (this.phase != Phase.RECORDING) {
            return false;
        }
        Metric metric = this.metrics[probe.ordinal()];
        long call = metric.calls++;
        if (probe.frameColumn >= 0 && this.frameSlot >= 0) {
            this.frameCounters[probe.frameColumn][this.frameSlot]++;
        }
        if (this.mode != Mode.DETAIL) {
            return false;
        }
        int withinBlock = (int) (call & (SAMPLE_PERIOD - 1));
        int block = (int) ((call >> 4) & (SAMPLE_PERIOD - 1));
        return withinBlock == block;
    }

    void recordSample(Probe probe, long startNanos, long endNanos) {
        if (this.phase != Phase.RECORDING || startNanos == 0L) {
            return;
        }
        this.metrics[probe.ordinal()].add(Math.max(0L, endNanos - startNanos));
    }

    /**
     * @return {@code true} when the scheduled duration expired and the caller should auto-stop.
     */
    boolean onFramePre(long now) {
        if (this.phase == Phase.WARMUP) {
            if (!this.warmupStarted) {
                this.warmupStarted = true;
                this.warmupFirstFrameNanos = now;
            }
            if (now - this.warmupFirstFrameNanos < this.warmupNanos) {
                return false;
            }
            this.phase = Phase.RECORDING;
            this.recordStartNanos = now;
            this.lastFramePreNanos = 0L;
        }
        if (this.phase != Phase.RECORDING) {
            return false;
        }
        if (now - this.recordStartNanos >= this.durationNanos) {
            return true;
        }
        if (this.frameOpen) {
            this.incompleteFrames++;
            this.frameOpen = false;
        }
        if (this.frameCount >= this.maxFrames) {
            this.droppedFrames++;
            this.frameSlot = -1;
            this.lastFramePreNanos = now;
            return false;
        }
        this.frameSlot = this.frameCount;
        this.frameTimeNanos[this.frameSlot] = Math.max(0L, now - this.recordStartNanos);
        this.frameIntervalNanos[this.frameSlot] = this.lastFramePreNanos == 0L ? -1L
                : Math.max(0L, now - this.lastFramePreNanos);
        this.lastFramePreNanos = now;
        this.currentFramePreNanos = now;
        this.frameOpen = true;
        return false;
    }

    void onFramePost(long now) {
        if (this.phase != Phase.RECORDING || !this.frameOpen || this.frameSlot < 0) {
            return;
        }
        this.frameRenderNanos[this.frameSlot] = Math.max(0L, now - this.currentFramePreNanos);
        this.frameCount++;
        this.frameOpen = false;
        this.frameSlot = -1;
    }

    void stop(long now) {
        if (this.phase == Phase.STOPPED) {
            return;
        }
        if (this.frameOpen) {
            this.incompleteFrames++;
            this.frameOpen = false;
        }
        this.phase = Phase.STOPPED;
        this.stopNanos = now;
    }

    long deadlineNanos() {
        return this.recordStartNanos + this.durationNanos;
    }

    void recordVisibility(Path path, int mask) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        if (path == Path.NORMAL) {
            this.visibilityNormalCalls++;
        } else {
            this.visibilityEpicFightCalls++;
        }
        if (mask == 0) {
            this.visibilityEmpty++;
        } else {
            this.visibilityMatched++;
        }
    }

    void recordEfPrepare() {
        if (this.phase == Phase.RECORDING) {
            this.efPrepareCalls++;
        }
    }

    void recordAnimationSkipped() {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        this.animationSkipped++;
        if (this.frameSlot >= 0) {
            this.frameCounters[5][this.frameSlot]++;
        }
    }

    void recordRendererCreation() {
        if (this.phase == Phase.RECORDING) {
            this.rendererCreations++;
        }
    }

    void recordOreColor(boolean hit, boolean rebuilt, int samples) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        if (hit) {
            this.oreColorCacheHits++;
        } else {
            this.oreColorCacheMisses++;
        }
        if (rebuilt) {
            this.oreColorRebuilt++;
        }
        this.oreColorSamples += Math.max(0, samples);
    }

    void recordScanReceived(int blocks, int bytes) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        this.scanResultsReceived++;
        this.scanBlocksReceived += Math.max(0, blocks);
        this.scanResultBytes += Math.max(0, bytes);
    }

    void recordScanGeometry(int blocks, int vertices) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        this.scanGeometryBlocks = blocks;
        this.scanGeometryVertices = vertices;
    }

    /**
     * Scan submissions are counted once per pass. A shadow-pass entry is a skip and never also
     * increments the main or surface counters, so the same geometry is not double-counted.
     */
    void recordScanRender(boolean shadowPass, boolean surfaces, boolean outlines) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        if (shadowPass) {
            this.scanShadowSkips++;
            return;
        }
        this.scanMainSubmissions++;
        if (surfaces) {
            this.scanSurfaceSubmissions++;
        }
        if (outlines) {
            this.scanOutlineSubmissions++;
        }
    }

    void recordEquipmentView(boolean rebuilt) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        if (rebuilt) {
            this.equipmentViewRebuilds++;
        } else {
            this.equipmentViewCacheHits++;
        }
    }

    void recordHudLayout() {
        if (this.phase == Phase.RECORDING) {
            this.hudLayoutBuilds++;
        }
    }

    void recordHudText() {
        if (this.phase == Phase.RECORDING) {
            this.hudTextUpdates++;
        }
    }

    void recordHudDraw() {
        if (this.phase == Phase.RECORDING) {
            this.hudDraws++;
        }
    }

    void recordTooltipStatic() {
        if (this.phase == Phase.RECORDING) {
            this.tooltipStaticBuilds++;
        }
    }

    void recordViewerCatalog(int records, int pluginPairs, int duplicates) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        this.viewerCatalogBuilds++;
        this.viewerCatalogRecords += Math.max(0, records);
        this.viewerPluginPairs += Math.max(0, pluginPairs);
        this.viewerDuplicateIds += Math.max(0, duplicates);
    }

    /**
     * Records the profiler's own frame-boundary bookkeeping cost. One sample is added per frame
     * callback; this does not include the off-state branch in rendering code.
     */
    void recordSelf(long nanos) {
        if (this.phase != Phase.RECORDING) {
            return;
        }
        Metric metric = this.metrics[Probe.PROFILE_SELF.ordinal()];
        metric.calls++;
        metric.add(Math.max(0L, nanos));
    }

    void recordFailure() {
        this.failures++;
    }

    void recordFirstSeen(Object key, String itemName, long now) {
        if (this.mode != Mode.COLD || this.phase != Phase.RECORDING) {
            return;
        }
        if (this.firstSeen.containsKey(key)) {
            return;
        }
        if (this.firstSeen.size() >= this.maxFirstSeen) {
            this.firstSeenDropped++;
            return;
        }
        long relative = Math.max(0L, now - this.recordStartNanos);
        this.firstSeen.put(key,
                new FirstSighting(itemName, this.frameCount, relative / 1_000_000.0));
    }

    Status status(long now) {
        long remaining;
        if (this.phase == Phase.RECORDING) {
            remaining = Math.max(0L, this.durationNanos - (now - this.recordStartNanos));
        } else if (this.phase == Phase.WARMUP) {
            long start = this.warmupStarted ? this.warmupFirstFrameNanos : now;
            remaining = Math.max(0L, this.warmupNanos - (now - start));
        } else {
            remaining = 0L;
        }
        return new Status(this.mode, this.phase, remaining, this.frameCount, this.failures);
    }

    ProfileReport report(String termination, long now, String createdAt,
            Map<String, String> environment, String renderMode) {
        long stop = this.stopNanos == 0L ? now : this.stopNanos;
        double effectiveSeconds = this.recordStartNanos == 0L ? 0.0
                : Math.max(0.0, (stop - this.recordStartNanos) / 1_000_000_000.0);

        long[] intervals = new long[this.frameCount];
        int intervalCount = 0;
        for (int i = 0; i < this.frameCount; i++) {
            if (this.frameIntervalNanos[i] >= 0L) {
                intervals[intervalCount++] = this.frameIntervalNanos[i];
            }
        }

        ProfileStats intervalStats = ProfileStats.fromNanos(intervals, intervalCount,
                this.frameCount, 0L, 1_000_000.0);
        ProfileStats renderStats = ProfileStats.fromNanos(this.frameRenderNanos, this.frameCount,
                this.frameCount, 0L, 1_000_000.0);

        Map<String, ProfileStats> metricStats = new java.util.LinkedHashMap<>();
        metricStats.put("visibility_resolve_normal_us",
                this.metrics[Probe.VISIBILITY_RESOLVE_NORMAL.ordinal()].stats(1_000.0));
        metricStats.put("visibility_resolve_epicfight_us",
                this.metrics[Probe.VISIBILITY_RESOLVE_EPICFIGHT.ordinal()].stats(1_000.0));
        metricStats.put("visibility_apply_us",
                this.metrics[Probe.VISIBILITY_APPLY.ordinal()].stats(1_000.0));
        metricStats.put("visibility_restore_us",
                this.metrics[Probe.VISIBILITY_RESTORE.ordinal()].stats(1_000.0));
        metricStats.put("armor_draw_us", this.metrics[Probe.ARMOR_DRAW.ordinal()].stats(1_000.0));
        metricStats.put("animation_us", this.metrics[Probe.ANIMATION.ordinal()].stats(1_000.0));
        metricStats.put("ef_prepare_us", this.metrics[Probe.EF_PREPARE.ordinal()].stats(1_000.0));
        metricStats.put("renderer_create_us",
                this.metrics[Probe.RENDERER_CREATE.ordinal()].stats(1_000.0));
        metricStats.put("ore_color_extract_us",
                this.metrics[Probe.ORE_COLOR_EXTRACT.ordinal()].stats(1_000.0));
        metricStats.put("ore_color_cluster_us",
                this.metrics[Probe.ORE_COLOR_CLUSTER.ordinal()].stats(1_000.0));
        metricStats.put("scan_geometry_build_us",
                this.metrics[Probe.SCAN_GEOMETRY_BUILD.ordinal()].stats(1_000.0));
        metricStats.put("scan_render_submit_us",
                this.metrics[Probe.SCAN_RENDER_SUBMIT.ordinal()].stats(1_000.0));
        metricStats.put("equipment_view_rebuild_us",
                this.metrics[Probe.EQUIPMENT_VIEW_REBUILD.ordinal()].stats(1_000.0));
        metricStats.put("hud_layout_us", this.metrics[Probe.HUD_LAYOUT.ordinal()].stats(1_000.0));
        metricStats.put("hud_draw_us", this.metrics[Probe.HUD_DRAW.ordinal()].stats(1_000.0));
        metricStats.put("hud_text_update_us",
                this.metrics[Probe.HUD_TEXT_UPDATE.ordinal()].stats(1_000.0));
        metricStats.put("tooltip_static_us",
                this.metrics[Probe.TOOLTIP_STATIC.ordinal()].stats(1_000.0));
        metricStats.put("viewer_catalog_build_us",
                this.metrics[Probe.VIEWER_CATALOG_BUILD.ordinal()].stats(1_000.0));
        metricStats.put("profile_self_us",
                this.metrics[Probe.PROFILE_SELF.ordinal()].stats(1_000.0));

        List<FirstSighting> sightings = new ArrayList<>(this.firstSeen.size());
        sightings.addAll(this.firstSeen.values());
        sightings.sort((a, b) -> Double.compare(a.relativeMs(), b.relativeMs()));

        Counters counters = new Counters(this.visibilityNormalCalls, this.visibilityEpicFightCalls,
                this.visibilityMatched, this.visibilityEmpty, this.efPrepareCalls,
                this.animationSkipped, this.rendererCreations,
                this.oreColorCacheHits, this.oreColorCacheMisses, this.oreColorRebuilt,
                this.oreColorSamples, this.scanResultsReceived, this.scanBlocksReceived,
                this.scanResultBytes, this.scanGeometryBlocks, this.scanGeometryVertices,
                this.scanMainSubmissions, this.scanShadowSkips, this.scanSurfaceSubmissions,
                this.scanOutlineSubmissions, this.equipmentViewRebuilds,
                this.equipmentViewCacheHits, this.hudLayoutBuilds, this.hudTextUpdates,
                this.hudDraws, this.tooltipStaticBuilds, this.viewerCatalogBuilds,
                this.viewerCatalogRecords, this.viewerPluginPairs, this.viewerDuplicateIds);

        return new ProfileReport(ProfileReport.FORMAT_VERSION, createdAt, this.mode.id(),
                termination, (int) (this.durationNanos / 1_000_000_000L),
                (int) (this.warmupNanos / 1_000_000_000L), effectiveSeconds, environment,
                renderMode, this.frameCount, this.incompleteFrames, this.droppedFrames,
                this.firstSeenDropped, intervalStats, renderStats, metricStats, counters, sightings,
                Arrays.copyOf(this.frameTimeNanos, this.frameCount),
                Arrays.copyOf(this.frameIntervalNanos, this.frameCount),
                Arrays.copyOf(this.frameRenderNanos, this.frameCount),
                copyCounters(0, this.frameCount), copyCounters(1, this.frameCount),
                copyCounters(2, this.frameCount), copyCounters(4, this.frameCount),
                copyCounters(3, this.frameCount), copyCounters(5, this.frameCount));
    }

    private int[] copyCounters(int column, int length) {
        return Arrays.copyOf(this.frameCounters[column], length);
    }

    public record Status(Mode mode, Phase phase, long remainingNanos, int frames, long failures) {
    }

    public record FirstSighting(String item, int frame, double relativeMs) {
    }

    public record Counters(long visibilityNormalCalls, long visibilityEpicFightCalls, long visibilityMatched,
            long visibilityEmpty, long efPrepareCalls, long animationSkipped,
            long rendererCreations, long oreColorCacheHits, long oreColorCacheMisses,
            long oreColorRebuilt, long oreColorSamples, long scanResultsReceived,
            long scanBlocksReceived, long scanResultBytes, long scanGeometryBlocks,
            long scanGeometryVertices, long scanMainSubmissions, long scanShadowSkips,
            long scanSurfaceSubmissions, long scanOutlineSubmissions, long equipmentViewRebuilds,
            long equipmentViewCacheHits, long hudLayoutBuilds, long hudTextUpdates, long hudDraws,
            long tooltipStaticBuilds, long viewerCatalogBuilds, long viewerCatalogRecords,
            long viewerPluginPairs, long viewerDuplicateIds) {
    }

    private static final class Metric {
        private final long[] samples;
        private int sampleCount;
        private long droppedSamples;
        private long calls;

        private Metric(int capacity) {
            this.samples = new long[capacity];
        }

        private void add(long nanos) {
            if (this.sampleCount >= this.samples.length) {
                this.droppedSamples++;
                return;
            }
            this.samples[this.sampleCount++] = nanos;
        }

        private ProfileStats stats(double divisor) {
            return ProfileStats.fromNanos(this.samples, this.sampleCount, this.calls,
                    this.droppedSamples, divisor);
        }
    }
}
