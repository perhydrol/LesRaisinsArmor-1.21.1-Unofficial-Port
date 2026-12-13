package me.xjqsh.lesraisinsarmor.client.profile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileReportTest {
    @TempDir
    Path temp;

    private static ProfileReport sampleReport() {
        ProfileSession session = new ProfileSession(ProfileSession.Mode.COLD, 0, 5L * 1_000_000_000L,
                100, 100, 16);
        session.onFramePre(1_000_000_000L);
        session.recordFirstSeen("item", "lrarmor:medical_helmet", 1_005_000_000L);
        session.recordScanRender(true, false, false);
        session.recordScanRender(false, false, true);
        session.onFramePost(1_016_000_000L);
        session.onFramePre(1_032_000_000L);
        session.onFramePost(1_050_000_000L);
        session.stop(2_000_000_000L);
        return session.report("manual", 2_000_000_000L, "2026-12-13T00:00:00Z",
                Map.of("minecraft", "1.21.1", "neoforge", "21.1.248"), "full");
    }

    @Test
    void writesSummaryFramesAndColdFirstSeen() throws Exception {
        ProfileReport report = sampleReport();
        assertTrue(report.writeTo(this.temp));

        String json = Files.readString(this.temp.resolve("summary.json"), StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        assertEquals(ProfileReport.FORMAT_VERSION, root.get("format_version").getAsInt());
        assertEquals("cold", root.get("mode").getAsString());
        assertEquals(2, root.getAsJsonObject("frames").get("count").getAsInt());
        assertTrue(root.has("first_seen"));
        assertTrue(root.getAsJsonObject("metrics").getAsJsonObject("animation_us")
                .get("p50").isJsonNull());
        assertFalse(json.contains(this.temp.toAbsolutePath().toString()));
        JsonObject counters = root.getAsJsonObject("counters");
        assertEquals(1, counters.get("scan_shadow_skips").getAsInt());
        assertEquals(1, counters.get("scan_main_submissions").getAsInt());
        assertEquals(1, counters.get("scan_outline_submissions").getAsInt());

        String csv = Files.readString(this.temp.resolve("frames.csv"), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("relative_ms,frame,frame_interval_ms"));
        assertTrue(csv.contains("# first_seen_item,first_seen_frame,first_seen_relative_ms"));
        assertTrue(csv.contains("lrarmor:medical_helmet,0,5.000"));

        assertEquals(1, root.getAsJsonArray("first_seen").size());
    }

    @Test
    void writeFailureIsReportedWithoutThrowing() {
        ProfileReport report = sampleReport();
        try {
            Files.createDirectories(this.temp.resolve("summary.json"));
        } catch (Exception exception) {
            throw new AssertionError(exception);
        }
        assertFalse(report.writeTo(this.temp));
    }
}
