package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.data.ModTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Client-thread sampler. It copies bounded pixel samples and fingerprints from the current baked
 * model, then returns plain arrays for background clustering. No sprite, model or level reference
 * escapes to the worker task.
 */
public final class OreColorExtractor {
    private static final int TARGET_SAMPLES = 1024;
    private static final int MAX_ANIMATED_FRAMES = 4;
    private static final int DIGEST_GRID = 16;
    private static final int BACKGROUND_GRID = 32;

    private OreColorExtractor() {
    }

    public record BackgroundCandidate(ResourceLocation blockId, String spriteName, String digest,
            OreColorAlgorithm.Grid grid) {
    }

    public record SpriteDigest(String name, int width, int height, int frames, String contentHash) {
    }


    public record Prepared(ResourceLocation blockId, String modelHash,
            List<OreColorEntry.SpriteDigest> digests, String backgroundId, String backgroundHash,
            List<OreColorAlgorithm.SampleBuffer> samples, List<OreColorAlgorithm.Grid> grids) {
        public OreColorAlgorithm.Result pick() {
            OreColorAlgorithm.Result best = null;
            if (grids.stream().anyMatch(grid -> grid != null)) {
                for (int i = 0; i < samples.size(); i++) {
                    OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples.get(i), grids.get(i));
                    if (result.usable()) {
                        best = choose(best, result);
                    }
                }
            }
            if (best == null) {
                for (OreColorAlgorithm.SampleBuffer sample : samples) {
                    OreColorAlgorithm.Result result = OreColorAlgorithm.pick(sample, null);
                    if (result.usable()) {
                        best = choose(best, result);
                    }
                }
            }
            return best == null ? new OreColorAlgorithm.Result(0, 0.0F, 0, 0, 0,
                    OreColorAlgorithm.Reason.TOO_FEW_SAMPLES) : best;
        }

        private static OreColorAlgorithm.Result choose(OreColorAlgorithm.Result current,
                OreColorAlgorithm.Result candidate) {
            if (current == null) {
                return candidate;
            }
            double score = candidate.confidence() * Math.sqrt(Math.max(1, candidate.mineralSamples()));
            double existing = current.confidence() * Math.sqrt(Math.max(1, current.mineralSamples()));
            return score > existing ? candidate : current;
        }
    }

    public static BackgroundLibrary backgroundLibrary() {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        addTagBlocks(ids, ModTags.ORE_GROUND_STONE);
        addTagBlocks(ids, ModTags.ORE_GROUND_DEEPSLATE);
        addTagBlocks(ids, ModTags.ORE_GROUND_NETHERRACK);
        for (String path : List.of("stone", "deepslate", "netherrack", "end_stone", "tuff", "blackstone",
                "granite", "diorite", "andesite", "basalt", "calcite", "dripstone_block", "sand",
                "red_sand")) {
            ids.add(ResourceLocation.withDefaultNamespace(path));
        }
        List<BackgroundCandidate> candidates = new ArrayList<>();
        for (ResourceLocation id : ids) {
            Block block = BuiltInRegistries.BLOCK.get(id);
            if (block == null || block == net.minecraft.world.level.block.Blocks.AIR) {
                continue;
            }
            try {
                BackgroundCandidate candidate = background(block, id);
                if (candidate != null) {
                    candidates.add(candidate);
                }
            } catch (RuntimeException ignored) {
                // A pack may replace a model with a dynamic one. It is simply not a background.
            }
        }
        return new BackgroundLibrary(List.copyOf(candidates));
    }

    public static Prepared prepare(BlockState state, BackgroundLibrary library) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create(0x1A2B3C4DL);
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            quads.addAll(model.getQuads(state, direction, random, ModelData.EMPTY, null));
        }
        quads.addAll(model.getQuads(state, null, random, ModelData.EMPTY, null));
        Set<TextureAtlasSprite> sprites = new LinkedHashSet<>();
        long modelHash = 0xCBF29CE484222325L;
        for (BakedQuad quad : quads) {
            sprites.add(quad.getSprite());
            modelHash = mix(modelHash, quad.getTintIndex());
            modelHash = mix(modelHash, quad.getDirection().ordinal());
            for (int vertex : quad.getVertices()) {
                modelHash = mix(modelHash, vertex);
            }
        }
        if (sprites.isEmpty()) {
            sprites.add(model.getParticleIcon(ModelData.EMPTY));
        }
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        List<OreColorAlgorithm.SampleBuffer> samples = new ArrayList<>();
        List<OreColorEntry.SpriteDigest> digests = new ArrayList<>();
        for (TextureAtlasSprite sprite : sprites) {
            if (sprite == null || sprite.contents() == null) {
                continue;
            }
            samples.add(sample(sprite));
            digests.add(digest(sprite));
        }
        BackgroundCandidate background = library.forHost(hostFor(state));
        List<OreColorAlgorithm.Grid> grids = new ArrayList<>(samples.size());
        for (int i = 0; i < samples.size(); i++) {
            grids.add(background == null ? null : background.grid());
        }
        return new Prepared(blockId, Long.toHexString(modelHash), List.copyOf(digests),
                background == null ? "none" : background.blockId().toString(),
                background == null ? "none" : background.digest(), List.copyOf(samples),
                java.util.Collections.unmodifiableList(new ArrayList<>(grids)));
    }

    private static void addTagBlocks(Set<ResourceLocation> ids, net.minecraft.tags.TagKey<Block> tag) {
        BuiltInRegistries.BLOCK.getTag(tag).ifPresent(holders -> holders.forEach(holder ->
                ids.add(BuiltInRegistries.BLOCK.getKey(holder.value()))));
    }

    @Nullable
    private static ResourceLocation hostFor(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getNamespace().equals("minecraft") && id.getPath().equals("ancient_debris")) {
            return null;
        }
        String path = id.getPath();
        if (path.startsWith("deepslate_")) {
            return ResourceLocation.withDefaultNamespace("deepslate");
        }
        if (path.startsWith("nether_") || path.endsWith("_nether_ore")) {
            return ResourceLocation.withDefaultNamespace("netherrack");
        }
        if (path.startsWith("end_")) {
            return ResourceLocation.withDefaultNamespace("end_stone");
        }
        if (path.startsWith("tuff_")) {
            return ResourceLocation.withDefaultNamespace("tuff");
        }
        if (path.startsWith("blackstone_")) {
            return ResourceLocation.withDefaultNamespace("blackstone");
        }
        if (path.startsWith("basalt_")) {
            return ResourceLocation.withDefaultNamespace("basalt");
        }
        if (path.startsWith("granite_")) {
            return ResourceLocation.withDefaultNamespace("granite");
        }
        if (path.startsWith("diorite_")) {
            return ResourceLocation.withDefaultNamespace("diorite");
        }
        if (path.startsWith("andesite_")) {
            return ResourceLocation.withDefaultNamespace("andesite");
        }
        if (path.startsWith("calcite_")) {
            return ResourceLocation.withDefaultNamespace("calcite");
        }
        if (path.startsWith("dripstone_")) {
            return ResourceLocation.withDefaultNamespace("dripstone_block");
        }
        return ResourceLocation.withDefaultNamespace("stone");
    }

    @Nullable
    private static BackgroundCandidate background(Block block, ResourceLocation id) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(block.defaultBlockState());
        TextureAtlasSprite sprite = model.getParticleIcon(ModelData.EMPTY);
        if (sprite == null || sprite.contents() == null) {
            return null;
        }
        int[] grid = grid(sprite, BACKGROUND_GRID);
        double threshold = threshold(grid, BACKGROUND_GRID);
        return new BackgroundCandidate(id, sprite.contents().name().toString(), contentHash(sprite),
                OreColorAlgorithm.Grid.of(BACKGROUND_GRID, BACKGROUND_GRID, grid, threshold));
    }

    private static OreColorAlgorithm.SampleBuffer sample(TextureAtlasSprite sprite) {
        SpriteContents contents = sprite.contents();
        int width = contents.width();
        int height = contents.height();
        int imageHeight = Math.max(height, contents.getOriginalImage().getHeight());
        int frames = Math.max(1, imageHeight / height);
        int framesToSample = Math.min(frames, MAX_ANIMATED_FRAMES);
        int step = Math.max(1, (int) Math.ceil(Math.sqrt((double) width * height * framesToSample
                / TARGET_SAMPLES)));
        int capacity = ((width + step - 1) / step) * ((height + step - 1) / step) * framesToSample;
        int[] argb = new int[capacity];
        float[] u = new float[capacity];
        float[] v = new float[capacity];
        int count = 0;
        for (int frame = 0; frame < framesToSample; frame++) {
            int frameIndex = framesToSample == 1 ? 0
                    : (int) Math.round((double) frame * (frames - 1) / (framesToSample - 1));
            for (int y = step / 2; y < height; y += step) {
                for (int x = step / 2; x < width; x += step) {
                    if (count >= capacity) {
                        break;
                    }
                    int pixel = sprite.getPixelRGBA(frameIndex, x, y);
                    argb[count] = OreColorMath.abgrToArgb(pixel);
                    u[count] = (x + 0.5F) / width;
                    v[count] = (y + 0.5F) / height;
                    count++;
                }
            }
        }
        return new OreColorAlgorithm.SampleBuffer(argb, u, v, count);
    }

    private static OreColorEntry.SpriteDigest digest(TextureAtlasSprite sprite) {
        SpriteContents contents = sprite.contents();
        int width = contents.width();
        int height = contents.height();
        int frames = Math.max(1, contents.getOriginalImage().getHeight() / height);
        return new OreColorEntry.SpriteDigest(contents.name().toString(), width, height, frames,
                contentHash(sprite));
    }

    private static String contentHash(TextureAtlasSprite sprite) {
        long hash = 0xCBF29CE484222325L;
        SpriteContents contents = sprite.contents();
        int width = contents.width();
        int height = contents.height();
        int frames = Math.max(1, contents.getOriginalImage().getHeight() / height);
        int framesToHash = Math.min(frames, MAX_ANIMATED_FRAMES);
        hash = mix(hash, width);
        hash = mix(hash, height);
        hash = mix(hash, frames);
        for (int frame = 0; frame < framesToHash; frame++) {
            int frameIndex = framesToHash == 1 ? 0
                    : (int) Math.round((double) frame * (frames - 1) / (framesToHash - 1));
            for (int gy = 0; gy < DIGEST_GRID; gy++) {
                for (int gx = 0; gx < DIGEST_GRID; gx++) {
                    int x = Math.min(width - 1, (int) ((gx + 0.5D) * width / DIGEST_GRID));
                    int y = Math.min(height - 1, (int) ((gy + 0.5D) * height / DIGEST_GRID));
                    hash = mix(hash, sprite.getPixelRGBA(frameIndex, x, y));
                }
            }
        }
        return Long.toHexString(hash);
    }

    private static int[] grid(TextureAtlasSprite sprite, int size) {
        SpriteContents contents = sprite.contents();
        int width = contents.width();
        int height = contents.height();
        int[] result = new int[size * size];
        for (int gy = 0; gy < size; gy++) {
            for (int gx = 0; gx < size; gx++) {
                int x = Math.min(width - 1, (int) ((gx + 0.5D) * width / size));
                int y = Math.min(height - 1, (int) ((gy + 0.5D) * height / size));
                result[gy * size + gx] = OreColorMath.abgrToArgb(sprite.getPixelRGBA(0, x, y));
            }
        }
        return result;
    }

    private static double threshold(int[] grid, int size) {
        List<Double> distances = new ArrayList<>(size * size * 2);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int color = grid[y * size + x];
                if (OreColorMath.alpha(color) < 32) {
                    continue;
                }
                double[] lab = OreColorMath.toOklab(color);
                if (x + 1 < size) {
                    addDistance(distances, lab, grid[y * size + x + 1]);
                }
                if (y + 1 < size) {
                    addDistance(distances, lab, grid[(y + 1) * size + x]);
                }
            }
        }
        // The 32x32 grid is an upsample of a 16x16 sprite, so most adjacent pairs are identical.
        // Those zeroes carry no information about background variation; use the upper quartile of
        // the non-zero neighbours instead of a lower-quartile value dominated by them.
        distances.removeIf(distance -> distance < 1.0E-6D);
        if (distances.isEmpty()) {
            return 0.02D;
        }
        distances.sort(Double::compare);
        double upperQuartile = distances.get(distances.size() * 3 / 4);
        return Math.max(0.015D, Math.min(0.060D, upperQuartile * 1.25D + 0.005D));
    }

    private static void addDistance(List<Double> distances, double[] lab, int other) {
        if (OreColorMath.alpha(other) >= 32) {
            distances.add(Math.sqrt(OreColorMath.distanceSquared(lab, OreColorMath.toOklab(other))));
        }
    }

    private static long mix(long hash, int value) {
        hash ^= value;
        return hash * 0x100000001B3L;
    }

    public static final class BackgroundLibrary {
        private final Map<ResourceLocation, BackgroundCandidate> byBlock;

        private BackgroundLibrary(List<BackgroundCandidate> candidates) {
            Map<ResourceLocation, BackgroundCandidate> map = new LinkedHashMap<>();
            for (BackgroundCandidate candidate : candidates) {
                map.putIfAbsent(candidate.blockId(), candidate);
            }
            this.byBlock = Map.copyOf(map);
        }

        @Nullable
        private BackgroundCandidate forHost(@Nullable ResourceLocation host) {
            return host == null ? null : byBlock.get(host);
        }
    }
}
