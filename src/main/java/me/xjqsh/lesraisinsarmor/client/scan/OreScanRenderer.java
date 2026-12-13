package me.xjqsh.lesraisinsarmor.client.scan;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.compat.iris.IrisCompat;
import me.xjqsh.lesraisinsarmor.config.ClientConfig;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

/**
 * World-space scan renderer. It runs at {@code AFTER_LEVEL}, which NeoForge dispatches from
 * {@code GameRenderer.renderLevel} after {@code LevelRenderer.renderLevel} returns and after Iris
 * has run its final composite. That timing comes from the 1.21.1 NeoForge and Iris sources rather
 * than an unverified render event.
 *
 * <p>The world model-view matrix is already popped by {@code LevelRenderer} before this stage, so
 * the camera rotation is re-applied from the event and restored in a finally block. Scan geometry
 * uses private {@link ByteBufferBuilder} instances and private {@link MultiBufferSource.BufferSource}
 * batches; no public RenderType batch owned by another mod is ended.</p>
 */
@EventBusSubscriber(modid = me.xjqsh.lesraisinsarmor.LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public final class OreScanRenderer {
    private static int geometrySession = -1;
    private static int geometryFingerprint;
    private static OreScanGeometry.Geometry geometry;

    private OreScanRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        ScanClientState.Result result = ScanClientState.current();
        if (result == null) {
            geometry = null;
            geometrySession = -1;
            geometryFingerprint = 0;
            return;
        }
        if (IrisCompat.isRenderingShadowPass()) {
            RenderProfiler.recordScanRender(true, false, false);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        if (result.expired(now)) {
            return;
        }
        int fingerprint = blockFingerprint(result, level);
        if (geometry == null || geometrySession != result.session()
                || geometryFingerprint != fingerprint) {
            long start = RenderProfiler.begin(ProfileSession.Probe.SCAN_GEOMETRY_BUILD);
            try {
                geometry = OreScanGeometry.build(result, level);
                geometrySession = result.session();
                geometryFingerprint = fingerprint;
                RenderProfiler.recordScanGeometry(geometry.blocks(), geometry.vertices());
            } catch (RuntimeException exception) {
                geometry = null;
                geometrySession = -1;
                geometryFingerprint = 0;
                return;
            } finally {
                RenderProfiler.end(ProfileSession.Probe.SCAN_GEOMETRY_BUILD, start);
            }
        }
        if (geometry == null) {
            return;
        }
        double reveal = result.revealRadius(now);
        float alpha = result.fadeAlpha(now);
        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        boolean surfaces = ScanRenderMode.effective(ClientConfig.scanRenderMode.get(),
                IrisCompat.isShaderPackInUse()).drawsSurfaces();
        boolean hidden = CommonConfig.enableScanXray.get();

        long submitStart = RenderProfiler.begin(ProfileSession.Probe.SCAN_RENDER_SUBMIT);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        modelView.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        boolean drewSurfaces = false;
        boolean drewLines = false;
        try {
            Buffers.clear();
            SequencedMap<RenderType, ByteBufferBuilder> fixed = new LinkedHashMap<>();
            fixed.put(ScanRenderTypes.SURFACES, Buffers.SURFACES);
            fixed.put(ScanRenderTypes.VISIBLE_LINES, Buffers.LINES);
            if (hidden) {
                fixed.put(ScanRenderTypes.XRAY_LINES, Buffers.XRAY);
            }
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediateWithBuffers(
                    fixed, Buffers.SHARED);
            if (surfaces) {
                drewSurfaces = drawSurfaces(buffers, poseStack, geometry.quads(), cameraPos,
                        result, level, reveal, alpha);
                if (drewSurfaces) {
                    buffers.endBatch(ScanRenderTypes.SURFACES);
                }
            }
            if (hidden) {
                boolean drewOutline = drawLines(buffers, poseStack.last().pose(),
                        geometry.outlineLines(), cameraPos, result, level, reveal, alpha * 0.45F,
                        ScanRenderTypes.XRAY_LINES);
                if (drewOutline) {
                    buffers.endBatch(ScanRenderTypes.XRAY_LINES);
                    drewLines = true;
                }
            }
            boolean drewVisible = drawLines(buffers, poseStack.last().pose(),
                    geometry.visibleLines(), cameraPos, result, level, reveal, alpha,
                    ScanRenderTypes.VISIBLE_LINES);
            if (drewVisible) {
                buffers.endBatch(ScanRenderTypes.VISIBLE_LINES);
                drewLines = true;
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderProfiler.end(ProfileSession.Probe.SCAN_RENDER_SUBMIT, submitStart);
        }
        RenderProfiler.recordScanRender(false, drewSurfaces, drewLines);
    }

    private static boolean drawSurfaces(MultiBufferSource.BufferSource buffers, PoseStack poseStack,
            List<OreScanGeometry.Quad> quads, Vec3 camera, ScanClientState.Result result,
            ClientLevel level, double reveal, float alpha) {
        boolean drew = false;
        VertexConsumer consumer = buffers.getBuffer(ScanRenderTypes.SURFACES);
        for (OreScanGeometry.Quad entry : quads) {
            BlockPos pos = entry.pos();
            if (!visible(level, result, pos, reveal)) {
                continue;
            }
            int tint = entry.tint();
            float r = ((tint >> 16) & 0xFF) / 255.0F;
            float g = ((tint >> 8) & 0xFF) / 255.0F;
            float b = (tint & 0xFF) / 255.0F;
            poseStack.pushPose();
            poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y,
                    pos.getZ() - camera.z);
            consumer.putBulkData(poseStack.last(), entry.quad(), r, g, b, alpha,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            drew = true;
        }
        return drew;
    }

    private static boolean drawLines(MultiBufferSource.BufferSource buffers, Matrix4f matrix,
            List<OreScanGeometry.Line> lines, Vec3 camera, ScanClientState.Result result,
            ClientLevel level, double reveal, float alpha, RenderType type) {
        boolean drew = false;
        VertexConsumer consumer = buffers.getBuffer(type);
        for (OreScanGeometry.Line line : lines) {
            if (!visible(level, result, line.from(), reveal)
                    && !visible(level, result, line.to(), reveal)) {
                continue;
            }
            float r = ((line.color() >> 16) & 0xFF) / 255.0F;
            float g = ((line.color() >> 8) & 0xFF) / 255.0F;
            float b = (line.color() & 0xFF) / 255.0F;
            float nx = Math.abs(line.to().getX() - line.from().getX());
            float ny = Math.abs(line.to().getY() - line.from().getY());
            float nz = Math.abs(line.to().getZ() - line.from().getZ());
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length > 0.0F) {
                nx /= length;
                ny /= length;
                nz /= length;
            } else {
                nx = 1.0F;
            }
            vertex(consumer, matrix, line.from(), camera, r, g, b, alpha, nx, ny, nz);
            vertex(consumer, matrix, line.to(), camera, r, g, b, alpha, nx, ny, nz);
            drew = true;
        }
        return drew;
    }

    private static int blockFingerprint(ScanClientState.Result result, ClientLevel level) {
        int hash = 1;
        for (BlockPos pos : result.positions()) {
            hash = 31 * hash + (level.isLoaded(pos) ? Block.getId(level.getBlockState(pos)) : 0);
        }
        return hash;
    }

    private static boolean visible(ClientLevel level, ScanClientState.Result result, BlockPos pos,
            double reveal) {
        return level.isLoaded(pos) && pos.distSqr(result.center()) <= reveal * reveal;
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, BlockPos pos, Vec3 camera,
            float r, float g, float b, float alpha, float nx, float ny, float nz) {
        consumer.addVertex(matrix, (float) (pos.getX() - camera.x), (float) (pos.getY() - camera.y),
                (float) (pos.getZ() - camera.z)).setColor(r, g, b, alpha).setNormal(nx, ny, nz);
    }

    /**
     * Persistent bounded direct buffers. Capacity grows only while the 512-block scan geometry
     * requires it and is reused for later scans; no GPU object is retained.
     */
    private static final class Buffers {
        private static final ByteBufferBuilder SURFACES = new ByteBufferBuilder(64 * 1024);
        private static final ByteBufferBuilder LINES = new ByteBufferBuilder(16 * 1024);
        private static final ByteBufferBuilder XRAY = new ByteBufferBuilder(16 * 1024);
        private static final ByteBufferBuilder SHARED = new ByteBufferBuilder(256);

        private Buffers() {
        }

        private static void clear() {
            SURFACES.clear();
            LINES.clear();
            XRAY.clear();
            SHARED.clear();
        }
    }
}
