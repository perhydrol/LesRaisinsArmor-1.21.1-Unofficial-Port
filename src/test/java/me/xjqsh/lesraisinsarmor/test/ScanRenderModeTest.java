package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.ScanRenderMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanRenderModeTest {
    @Test
    void autoFallsBackToOutlinesOnlyUnderShaders() {
        assertSame(ScanRenderMode.FULL, ScanRenderMode.effective(ScanRenderMode.AUTO, false));
        assertSame(ScanRenderMode.OUTLINE_ONLY,
                ScanRenderMode.effective(ScanRenderMode.AUTO, true));
    }

    @Test
    void explicitModesOverrideIrisDetection() {
        assertSame(ScanRenderMode.FULL, ScanRenderMode.effective(ScanRenderMode.FULL, true));
        assertSame(ScanRenderMode.OUTLINE_ONLY,
                ScanRenderMode.effective(ScanRenderMode.OUTLINE_ONLY, false));
    }

    @Test
    void onlyFullDrawsSurfaces() {
        assertTrue(ScanRenderMode.FULL.drawsSurfaces());
        assertFalse(ScanRenderMode.AUTO.drawsSurfaces());
        assertFalse(ScanRenderMode.OUTLINE_ONLY.drawsSurfaces());
    }

    @Test
    void nullRequestUsesTheAutomaticPolicy() {
        assertSame(ScanRenderMode.FULL, ScanRenderMode.effective(null, false));
        assertSame(ScanRenderMode.OUTLINE_ONLY, ScanRenderMode.effective(null, true));
    }
}
