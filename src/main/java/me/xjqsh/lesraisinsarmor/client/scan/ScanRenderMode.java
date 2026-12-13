package me.xjqsh.lesraisinsarmor.client.scan;

/**
 * Client scan presentation policy. {@link #AUTO} keeps the conservative outline-only look while a
 * shader pack is active and uses full textured surfaces otherwise. {@link #FULL} always requests
 * textured surfaces; those are drawn after Iris' final composite, so they use the vanilla shader
 * and are not integrated into the pack's emissive pipeline. Outlines are always submitted so the
 * scan remains visible when surface shading is unavailable.
 */
public enum ScanRenderMode {
    AUTO,
    FULL,
    OUTLINE_ONLY;

    public boolean drawsSurfaces() {
        return this == FULL;
    }

    public static ScanRenderMode effective(ScanRenderMode requested, boolean shaderPackInUse) {
        if (requested == null) {
            return shaderPackInUse ? OUTLINE_ONLY : FULL;
        }
        return switch (requested) {
            case AUTO -> shaderPackInUse ? OUTLINE_ONLY : FULL;
            case FULL -> FULL;
            case OUTLINE_ONLY -> OUTLINE_ONLY;
        };
    }
}
