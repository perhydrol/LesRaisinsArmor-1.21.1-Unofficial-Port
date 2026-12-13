package me.xjqsh.lesraisinsarmor.client.scan;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

/**
 * Dedicated scan render types. All three write to the main framebuffer and never use the shared
 * {@code RenderType.translucent()} or {@code RenderType.lines()} buffers. They are submitted after
 * the world (and Iris' final composite), so the default target matters: the vanilla translucent and
 * line targets are no longer composited at that point.
 *
 * <p>Iris replaces {@code RENDERTYPE_LINES_SHADER} only while its world pipeline is active and the
 * main framebuffer is bound. This renderer runs after finalization, so the vanilla line shader is
 * used; the shadow pass is skipped explicitly before any submission.</p>
 */
public final class ScanRenderTypes {
    public static final RenderType SURFACES = RenderType.create(
            "lrarmor_scan_surfaces",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            262144,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_TRANSLUCENT_SHADER)
                    .setTextureState(RenderStateShard.BLOCK_SHEET_MIPPED)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setOutputState(RenderStateShard.MAIN_TARGET)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .createCompositeState(false));

    /** Depth-tested edge lines. Depth writing is disabled so the scan does not alter later passes. */
    public static final RenderType VISIBLE_LINES = lines("lrarmor_scan_visible_lines",
            RenderStateShard.LEQUAL_DEPTH_TEST);

    /** Through-block edges: no depth test, color write only, always main target. */
    public static final RenderType XRAY_LINES = lines("lrarmor_scan_xray_lines",
            RenderStateShard.NO_DEPTH_TEST);

    private ScanRenderTypes() {
    }

    private static RenderType lines(String name, RenderStateShard.DepthTestStateShard depthTest) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES,
                1536,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                        .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(RenderStateShard.MAIN_TARGET)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setDepthTestState(depthTest)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false));
    }
}
