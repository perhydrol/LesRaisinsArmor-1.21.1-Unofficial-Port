package me.xjqsh.lesraisinsarmor.client.scan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One immutable geometry build per scan result. Visible faces keep their baked UVs and block tint
 * for a full-bright textured surface; exposed edges are bright, depth-tested lines and the full
 * block silhouette is available as a weak x-ray outline. Drawing the full silhouette avoids
 * classifying an ore as visible just because it touches air behind a wall.
 *
 * <p>The build is client-thread-only. It is rebuilt when the scan session ends, resources reload,
 * or the client-side block states at the bounded result positions change.</p>
 */
public final class OreScanGeometry {
    public static final int MAX_BLOCKS = 512;

    public record Quad(BlockPos pos, BakedQuad quad, int tint) {
    }

    public record Line(BlockPos from, BlockPos to, int color) {
    }

    public record Geometry(int session, List<Quad> quads, List<Line> visibleLines,
            List<Line> outlineLines, int blocks, int vertices) {
    }

    private OreScanGeometry() {
    }

    public static Geometry build(ScanClientState.Result result, net.minecraft.client.multiplayer.ClientLevel level) {
        List<Quad> quads = new ArrayList<>();
        Set<Edge> visible = new LinkedHashSet<>();
        Set<Edge> outline = new LinkedHashSet<>();
        int blocks = 0;
        int vertices = 0;
        for (BlockPos pos : result.positions()) {
            if (blocks >= MAX_BLOCKS || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(me.xjqsh.lesraisinsarmor.data.ModTags.ORES)
                    || state.is(me.xjqsh.lesraisinsarmor.data.ModTags.ORE_SCAN_BLACKLIST)) {
                continue;
            }
            blocks++;
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            RandomSource random = RandomSource.create(pos.asLong());
            int tint = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
            if (tint == -1) {
                tint = 0xFFFFFF;
            }
            int color = OreColorService.colorFor(state);
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pos.relative(direction);
                boolean occluded = level.isLoaded(neighbour)
                        && level.getBlockState(neighbour).isSolidRender(level, neighbour);
                addFaceEdges(outline, pos, direction, color);
                if (occluded) {
                    continue;
                }
                List<BakedQuad> faceQuads = model.getQuads(state, direction, random,
                        ModelData.EMPTY, null);
                for (BakedQuad quad : faceQuads) {
                    quads.add(new Quad(pos, quad, tint));
                    vertices += 4;
                }
                addFaceEdges(visible, pos, direction, color);
            }
            List<BakedQuad> unculled = model.getQuads(state, null, random, ModelData.EMPTY, null);
            for (BakedQuad quad : unculled) {
                quads.add(new Quad(pos, quad, tint));
                vertices += 4;
            }
        }
        List<Line> visibleLines = new ArrayList<>(visible.size());
        visible.forEach(edge -> visibleLines.add(edge.toLine()));
        List<Line> outlineLines = new ArrayList<>(outline.size());
        outline.forEach(edge -> outlineLines.add(edge.toLine()));
        return new Geometry(result.session(), List.copyOf(quads), List.copyOf(visibleLines),
                List.copyOf(outlineLines), blocks, vertices);
    }

    private static void addFaceEdges(Set<Edge> target, BlockPos pos, Direction direction, int color) {
        float[][] corners = switch (direction) {
            case DOWN -> new float[][]{{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}};
            case UP -> new float[][]{{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}};
            case NORTH -> new float[][]{{0, 0, 0}, {0, 1, 0}, {1, 1, 0}, {1, 0, 0}};
            case SOUTH -> new float[][]{{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}};
            case WEST -> new float[][]{{0, 0, 0}, {1, 0, 0}, {1, 1, 0}, {0, 1, 0}};
            case EAST -> new float[][]{{1, 0, 1}, {0, 0, 1}, {0, 1, 1}, {1, 1, 1}};
        };
        for (int i = 0; i < 4; i++) {
            BlockPos a = pos.offset((int) corners[i][0], (int) corners[i][1], (int) corners[i][2]);
            BlockPos b = pos.offset((int) corners[(i + 1) % 4][0], (int) corners[(i + 1) % 4][1],
                    (int) corners[(i + 1) % 4][2]);
            target.add(Edge.of(a, b, color));
        }
    }

    private record Edge(BlockPos a, BlockPos b, int color) {
        private static Edge of(BlockPos first, BlockPos second, int color) {
            return first.asLong() <= second.asLong()
                    ? new Edge(first, second, color) : new Edge(second, first, color);
        }

        private Line toLine() {
            return new Line(a, b, color);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Edge edge && a.equals(edge.a) && b.equals(edge.b);
        }

        @Override
        public int hashCode() {
            return 31 * a.hashCode() + b.hashCode();
        }
    }
}
