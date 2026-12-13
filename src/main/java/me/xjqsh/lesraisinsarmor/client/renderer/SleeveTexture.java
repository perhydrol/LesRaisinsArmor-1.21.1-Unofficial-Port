package me.xjqsh.lesraisinsarmor.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SleeveTexture extends DynamicTexture {
    private static final int SCALE = 4;
    private final BakedGeoModel model;

    private SleeveTexture(NativeImage image, BakedGeoModel model) {
        super(image);
        this.model = model;
    }

    public static ResourceLocation resolve(BedrockArmorRenderer renderer, LrArmorItem item, boolean slim) {
        var geo = renderer.getGeoModel();
        var model = geo.getBakedModel(geo.getModelResource(item, renderer));
        var source = renderer.getTextureLocation(item);
        var id = source.withPrefix(slim ? "sleeves/slim/" : "sleeves/wide/");
        var client = Minecraft.getInstance();
        var textures = client.getTextureManager();
        if (textures.getTexture(id, null) instanceof SleeveTexture cached && cached.model == model) {
            return id;
        }

        var image = new NativeImage(64 * SCALE, 64 * SCALE, true);
        try (var stream = client.getResourceManager().open(source);
                var pixels = NativeImage.read(stream)) {
            int width = slim ? 3 : 4;
            model.getBone("armorRightArm").ifPresent(b -> project(b, pixels, image, 40, 32, width));
            model.getBone("armorLeftArm").ifPresent(b -> project(b, pixels, image, 48, 48, width));
        } catch (IOException e) {
            // Cache the transparent fallback until the model reloads.
            LesRaisinsArmor.LOGGER.warn("Cannot load sleeve source {}", source, e);
        }
        textures.register(id, new SleeveTexture(image, model));
        return id;
    }

    private record Surface(GeoVertex[] uv, Vector3f[] points) {}

    static void project(GeoBone bone, NativeImage pixels, NativeImage image, int x, int y, int width) {
        List<Surface> surfaces = new ArrayList<>();
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (var cube : bone.getCubes()) {
            PoseStack pose = new PoseStack();
            pose.scale(-1, -1, 1);
            RenderUtil.translateToPivotPoint(pose, cube);
            RenderUtil.rotateMatrixAroundCube(pose, cube);
            RenderUtil.translateAwayFromPivotPoint(pose, cube);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                Vector3f[] points = new Vector3f[4];
                for (int i = 0; i < 4; i++) {
                    points[i] = pose.last().pose().transformPosition(
                            new Vector3f(quad.vertices()[i].position()));
                    min.min(points[i]);
                    max.max(points[i]);
                }
                surfaces.add(new Surface(quad.vertices(), points));
            }
        }
        if (surfaces.isEmpty()) {
            return;
        }
        Vector3f size = max.sub(min).max(new Vector3f(1e-6f));
        for (Surface surface : surfaces) {
            for (Vector3f point : surface.points) {
                point.sub(min).div(size);
            }
        }

        // Vanilla ModelPart box UV layout. Each face uses its own depth buffer.
        Face.WEST.draw(surfaces, pixels, image, x, y + 4, 4, 12);
        Face.NORTH.draw(surfaces, pixels, image, x + 4, y + 4, width, 12);
        Face.EAST.draw(surfaces, pixels, image, x + 4 + width, y + 4, 4, 12);
        Face.SOUTH.draw(surfaces, pixels, image, x + 8 + width, y + 4, width, 12);
        Face.UP.draw(surfaces, pixels, image, x + 4, y, width, 4);
        Face.DOWN.draw(surfaces, pixels, image, x + 4 + width, y, width, 4);
    }

    private enum Face {
        WEST, NORTH, EAST, SOUTH, UP, DOWN;

        private Vector3f view(Vector3f p) {
            return switch (this) {
                case WEST -> new Vector3f(1 - p.z, p.y, -p.x);
                case NORTH -> new Vector3f(p.x, p.y, -p.z);
                case EAST -> new Vector3f(p.z, p.y, p.x);
                case SOUTH -> new Vector3f(1 - p.x, p.y, p.z);
                case UP -> new Vector3f(p.x, 1 - p.z, -p.y);
                case DOWN -> new Vector3f(p.x, 1 - p.z, p.y);
            };
        }

        void draw(List<Surface> surfaces, NativeImage pixels, NativeImage image,
                int x, int y, int width, int height) {
            int w = width * SCALE;
            int h = height * SCALE;
            float[] depth = new float[w * h];
            Arrays.fill(depth, Float.NEGATIVE_INFINITY);
            for (Surface face : surfaces) {
                Vector3f a = view(face.points[0]);
                Vector3f b = view(face.points[1]).sub(a);
                Vector3f c = view(face.points[3]).sub(a);
                float det = b.x * c.y - b.y * c.x;
                if (Math.abs(det) < 1e-7f) {
                    continue;
                }
                for (int j = 0; j < h; j++) {
                    for (int i = 0; i < w; i++) {
                        float dx = (i + 0.5f) / w - a.x;
                        float dy = (j + 0.5f) / h - a.y;
                        float u = (dx * c.y - dy * c.x) / det;
                        float v = (dy * b.x - dx * b.y) / det;
                        float z = a.z + b.z * u + c.z * v;
                        int index = j * w + i;
                        if (u < 0 || u > 1 || v < 0 || v > 1 || z <= depth[index]) {
                            continue;
                        }
                        int color = sample(pixels, face.uv, u, v);
                        if ((color >>> 24) != 0) {
                            depth[index] = z;
                            image.setPixelRGBA(x * SCALE + i, y * SCALE + j, color);
                        }
                    }
                }
            }
        }

        private static int sample(NativeImage pixels, GeoVertex[] vertices, float u, float v) {
            GeoVertex a = vertices[0];
            GeoVertex b = vertices[1];
            GeoVertex c = vertices[3];
            float s = a.texU() + u * (b.texU() - a.texU()) + v * (c.texU() - a.texU());
            float t = a.texV() + u * (b.texV() - a.texV()) + v * (c.texV() - a.texV());
            int w = pixels.getWidth();
            int h = pixels.getHeight();
            return pixels.getPixelRGBA(Math.clamp((int) (s * w), 0, w - 1),
                    Math.clamp((int) (t * h), 0, h - 1));
        }
    }
}
