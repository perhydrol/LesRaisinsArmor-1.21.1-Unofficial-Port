package me.xjqsh.lesraisinsarmor.client.profile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Immutable report payload. Writing happens on a worker thread and only touches JDK types and the
 * already-copied primitive buffers, so no live game object is retained by the export task.
 */
public record ProfileReport(int formatVersion, String createdAt, String mode, String termination,
        int requestedSeconds, int warmupSeconds, double effectiveSeconds,
        Map<String, String> environment, String renderMode, int frameCount, int incompleteFrames,
        int droppedFrames, int firstSeenDropped, ProfileStats frameIntervalMs,
        ProfileStats frameRenderMs, Map<String, ProfileStats> metrics,
        ProfileSession.Counters counters, List<ProfileSession.FirstSighting> firstSeen,
        long[] frameTimeNanos, long[] frameIntervalNanos, long[] frameRenderNanos,
        int[] visibilityNormalCalls, int[] visibilityEpicFightCalls, int[] armorDrawCalls,
        int[] efPrepareCalls, int[] animationCalls, int[] animationSkippedCalls) {
    public static final int FORMAT_VERSION = 3;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
            .serializeNulls().create();

    public boolean writeTo(Path directory) {
        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("summary.json"), this.summaryJson(),
                    StandardCharsets.UTF_8);
            return this.writeCsv(directory.resolve("frames.csv"));
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    private String summaryJson() {
        JsonObject root = new JsonObject();
        root.addProperty("format_version", this.formatVersion);
        root.addProperty("created_at", this.createdAt);
        root.addProperty("mode", this.mode);
        root.addProperty("termination", this.termination);
        root.addProperty("requested_seconds", this.requestedSeconds);
        root.addProperty("warmup_seconds", this.warmupSeconds);
        root.addProperty("effective_seconds", round(this.effectiveSeconds, 3));
        root.addProperty("render_mode", this.renderMode);

        JsonObject environment = new JsonObject();
        this.environment.forEach(environment::addProperty);
        root.add("environment", environment);

        JsonObject frames = new JsonObject();
        frames.addProperty("count", this.frameCount);
        frames.addProperty("incomplete", this.incompleteFrames);
        frames.addProperty("dropped", this.droppedFrames);
        frames.add("interval_ms", statsJson(this.frameIntervalMs));
        frames.add("render_ms", statsJson(this.frameRenderMs));
        frames.addProperty("over_16_67_ms", countOver(this.frameIntervalNanos, 16_666_667L));
        frames.addProperty("over_33_33_ms", countOver(this.frameIntervalNanos, 33_333_333L));
        frames.addProperty("over_50_ms", countOver(this.frameIntervalNanos, 50_000_000L));
        root.add("frames", frames);

        JsonObject counters = new JsonObject();
        counters.addProperty("visibility_normal_calls", this.counters.visibilityNormalCalls());
        counters.addProperty("visibility_epicfight_calls", this.counters.visibilityEpicFightCalls());
        counters.addProperty("visibility_matched", this.counters.visibilityMatched());
        counters.addProperty("visibility_empty", this.counters.visibilityEmpty());
        counters.addProperty("ef_prepare_calls", this.counters.efPrepareCalls());
        counters.addProperty("animation_skipped", this.counters.animationSkipped());
        counters.addProperty("renderer_creations", this.counters.rendererCreations());
        counters.addProperty("ore_color_cache_hits", this.counters.oreColorCacheHits());
        counters.addProperty("ore_color_cache_misses", this.counters.oreColorCacheMisses());
        counters.addProperty("ore_color_rebuilt", this.counters.oreColorRebuilt());
        counters.addProperty("ore_color_samples", this.counters.oreColorSamples());
        counters.addProperty("scan_results_received", this.counters.scanResultsReceived());
        counters.addProperty("scan_blocks_received", this.counters.scanBlocksReceived());
        counters.addProperty("scan_result_bytes", this.counters.scanResultBytes());
        counters.addProperty("scan_geometry_blocks", this.counters.scanGeometryBlocks());
        counters.addProperty("scan_geometry_vertices", this.counters.scanGeometryVertices());
        counters.addProperty("scan_main_submissions", this.counters.scanMainSubmissions());
        counters.addProperty("scan_shadow_skips", this.counters.scanShadowSkips());
        counters.addProperty("scan_surface_submissions", this.counters.scanSurfaceSubmissions());
        counters.addProperty("scan_outline_submissions", this.counters.scanOutlineSubmissions());
        counters.addProperty("equipment_view_rebuilds", this.counters.equipmentViewRebuilds());
        counters.addProperty("equipment_view_cache_hits", this.counters.equipmentViewCacheHits());
        counters.addProperty("hud_layout_builds", this.counters.hudLayoutBuilds());
        counters.addProperty("hud_text_updates", this.counters.hudTextUpdates());
        counters.addProperty("hud_draws", this.counters.hudDraws());
        counters.addProperty("tooltip_static_builds", this.counters.tooltipStaticBuilds());
        counters.addProperty("viewer_catalog_builds", this.counters.viewerCatalogBuilds());
        counters.addProperty("viewer_catalog_records", this.counters.viewerCatalogRecords());
        counters.addProperty("viewer_plugin_pairs", this.counters.viewerPluginPairs());
        counters.addProperty("viewer_duplicate_ids", this.counters.viewerDuplicateIds());
        counters.addProperty("first_seen_dropped", this.firstSeenDropped);
        root.add("counters", counters);

        JsonObject metrics = new JsonObject();
        this.metrics.forEach((name, stats) -> metrics.add(name, statsJson(stats)));
        root.add("metrics", metrics);

        if ("cold".equals(this.mode)) {
            JsonArray firstSeen = new JsonArray();
            for (ProfileSession.FirstSighting sighting : this.firstSeen) {
                JsonObject entry = new JsonObject();
                entry.addProperty("item", sighting.item());
                entry.addProperty("frame", sighting.frame());
                entry.addProperty("relative_ms", round(sighting.relativeMs(), 3));
                firstSeen.add(entry);
            }
            root.add("first_seen", firstSeen);
        }

        JsonArray notes = new JsonArray();
        notes.add("frame_render_is_client_thread_elapsed_time_not_gpu_time");
        notes.add("armor_draw_and_visibility_are_mod_callback_times_not_whole_epicfight_or_gpu_time");
        notes.add("first_seen_is_an_observation_not_proof_of_a_model_cache_miss");
        notes.add("detail_metrics_sample_one_call_per_16_call_block");
        notes.add("detail_metrics_store_raw_nanosecond_samples_not_histogram_buckets");
        if (this.anyLowConfidence()) {
            notes.add("p99_is_low_confidence_when_samples_are_below_100");
        }
        root.add("notes", notes);

        return GSON.toJson(root);
    }

    private boolean writeCsv(Path file) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("relative_ms,frame,frame_interval_ms,frame_render_ms,"
                    + "visibility_normal_calls,visibility_epicfight_calls,armor_draw_calls,"
                    + "ef_prepare_calls,animation_calls,animation_skipped_calls");
            writer.newLine();
            for (int i = 0; i < this.frameCount; i++) {
                writer.write(String.format(Locale.ROOT, "%.3f,%d,",
                        this.frameTimeNanos[i] / 1_000_000.0, i));
                if (this.frameIntervalNanos[i] >= 0L) {
                    writer.write(String.format(Locale.ROOT, "%.3f",
                            this.frameIntervalNanos[i] / 1_000_000.0));
                }
                writer.write(",");
                writer.write(String.format(Locale.ROOT, "%.3f",
                        this.frameRenderNanos[i] / 1_000_000.0));
                writer.write(String.format(Locale.ROOT, ",%d,%d,%d,%d,%d,%d",
                        this.visibilityNormalCalls[i], this.visibilityEpicFightCalls[i],
                        this.armorDrawCalls[i], this.efPrepareCalls[i], this.animationCalls[i],
                        this.animationSkippedCalls[i]));
                writer.newLine();
            }

            if ("cold".equals(this.mode) && !this.firstSeen.isEmpty()) {
                writer.newLine();
                writer.write("# first_seen_item,first_seen_frame,first_seen_relative_ms");
                writer.newLine();
                for (ProfileSession.FirstSighting sighting : this.firstSeen) {
                    writer.write(String.format(Locale.ROOT, "%s,%d,%.3f", sighting.item(),
                            sighting.frame(), sighting.relativeMs()));
                    writer.newLine();
                }
            }
        }
        return true;
    }

    private boolean anyLowConfidence() {
        if (this.frameIntervalMs.lowConfidence() || this.frameRenderMs.lowConfidence()) {
            return true;
        }
        for (ProfileStats stats : this.metrics.values()) {
            if (stats.lowConfidence()) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject statsJson(ProfileStats stats) {
        JsonObject json = new JsonObject();
        json.addProperty("calls", stats.calls());
        json.addProperty("samples", stats.samples());
        json.addProperty("dropped_samples", stats.droppedSamples());
        json.addProperty("available", stats.available());
        json.addProperty("low_confidence", stats.lowConfidence());
        json.add("p50", number(stats.p50()));
        json.add("p95", number(stats.p95()));
        json.add("p99", number(stats.p99()));
        json.add("max", number(stats.max()));
        return json;
    }

    private static com.google.gson.JsonElement number(double value) {
        if (Double.isNaN(value)) {
            return JsonNull.INSTANCE;
        }
        return new com.google.gson.JsonPrimitive(round(value, 3));
    }

    private static int countOver(long[] samples, long thresholdNanos) {
        int count = 0;
        for (long sample : samples) {
            if (sample > thresholdNanos) {
                count++;
            }
        }
        return count;
    }

    private static double round(double value, int digits) {
        double scale = Math.pow(10.0, digits);
        return Math.round(value * scale) / scale;
    }
}
