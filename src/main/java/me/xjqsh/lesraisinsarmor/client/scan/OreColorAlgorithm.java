package me.xjqsh.lesraisinsarmor.client.scan;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic ore representative-colour selection. Inputs are limited pixel samples copied from
 * the atlas; this class never touches sprites, models, packs or game registries.
 *
 * <p>Opaque ore pixels are compared with a normalized background grid in OKLab. When the local
 * difference is below the background's own variation threshold the pixel is discarded. The
 * remaining pixels are clustered into at most four deterministic clusters; the winning cluster is
 * scored by population and contrast against the background. Low-saturation colours are retained
 * because saturation is never used as a filter.</p>
 */
public final class OreColorAlgorithm {
    public static final int VERSION = 4;
    private static final int MAX_CLUSTERS = 4;
    private static final int MAX_ITERATIONS = 8;
    private static final double MIN_CONTRAST = 0.045D;

    private OreColorAlgorithm() {
    }

    public enum Reason {
        CLUSTERED,
        NO_BACKGROUND,
        BACKGROUND_REMOVED_ALL,
        TOO_FEW_SAMPLES,
        LOW_CONTRAST
    }

    public record SampleBuffer(int[] argb, float[] u, float[] v, int count) {
        public SampleBuffer {
            if (argb == null || u == null || v == null
                    || argb.length < count || u.length < count || v.length < count) {
                throw new IllegalArgumentException("Sample buffer arrays are shorter than count");
            }
        }
    }

    /** Normalized background grid sampled at the same UV as the ore sprite. */
    public static final class Grid {
        private final double threshold;
        private final double[][] palette;
        private final boolean neutralHost;
        private final double minLightness;
        private final double maxLightness;

        private Grid(double[][] lab, double threshold) {
            this.threshold = threshold;
            this.palette = buildPalette(lab);
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            boolean neutral = true;
            boolean any = false;
            for (double[] color : lab) {
                if (color == null) {
                    continue;
                }
                any = true;
                min = Math.min(min, color[0]);
                max = Math.max(max, color[0]);
                if (Math.sqrt(color[1] * color[1] + color[2] * color[2]) >= 0.03D) {
                    neutral = false;
                }
            }
            this.neutralHost = neutral && any;
            this.minLightness = any ? min : 0.0D;
            this.maxLightness = any ? max : 0.0D;
        }

        public static Grid of(int width, int height, int[] argb, double threshold) {
            if (width <= 0 || height <= 0 || argb.length < width * height) {
                throw new IllegalArgumentException("Invalid background grid");
            }
            double[][] lab = new double[width * height][];
            for (int i = 0; i < width * height; i++) {
                if (OreColorMath.alpha(argb[i]) >= 32) {
                    lab[i] = OreColorMath.toOklab(argb[i]);
                }
            }
            return new Grid(lab, Math.max(0.008D, threshold));
        }

        /**
         * Host textures swap a few grey shades between their plain and ore variants. For neutral
         * hosts, grey pixels inside the host's lightness envelope (plus a small margin) are
         * background even when their exact shade is absent from the plain block texture. Dark coal
         * and light quartz fall outside the envelope; tinted minerals have chroma above the cutoff.
         */
        private boolean matchesBackground(double[] value) {
            if (this.neutralHost) {
                double chroma = Math.sqrt(value[1] * value[1] + value[2] * value[2]);
                if (chroma < 0.025D && value[0] >= this.minLightness - 0.065D
                        && value[0] <= this.maxLightness + 0.065D) {
                    return true;
                }
            }
            return distanceToPaletteSquared(value) < this.threshold * this.threshold;
        }

        /** Distance to the closest background colour, independent of UV alignment. */
        private double distanceToPaletteSquared(double[] value) {
            double best = Double.MAX_VALUE;
            for (double[] color : palette) {
                best = Math.min(best, OreColorMath.distanceSquared(value, color));
            }
            return best == Double.MAX_VALUE ? Double.MAX_VALUE : best;
        }

        private double[][] palette() {
            return palette;
        }

        private static double[][] buildPalette(double[][] lab) {
            Map<Integer, double[]> bins = new LinkedHashMap<>();
            for (double[] value : lab) {
                if (value == null) {
                    continue;
                }
                int key = quantize(value);
                bins.putIfAbsent(key, value);
            }
            return bins.values().toArray(double[][]::new);
        }
    }

    public record Result(int argb, float confidence, int mineralSamples, int opaqueSamples,
            int clusters, Reason reason) {
        public boolean usable() {
            return argb != 0 && (reason == Reason.CLUSTERED || reason == Reason.NO_BACKGROUND)
                    && mineralSamples >= 8;
        }
    }

    public static Result pick(SampleBuffer ore, @Nullable Grid background) {
        if (ore == null || ore.count() == 0) {
            return new Result(0, 0.0F, 0, 0, 0, Reason.TOO_FEW_SAMPLES);
        }
        List<double[]> minerals = new ArrayList<>(ore.count());
        int opaque = 0;
        for (int i = 0; i < ore.count(); i++) {
            int color = ore.argb()[i];
            if (OreColorMath.alpha(color) < 32) {
                continue;
            }
            opaque++;
            double[] lab = OreColorMath.toOklab(color);
            if (background != null && background.matchesBackground(lab)) {
                continue;
            }
            minerals.add(lab);
        }
        if (minerals.size() < 8) {
            return new Result(0, 0.0F, minerals.size(), opaque, 0, Reason.BACKGROUND_REMOVED_ALL);
        }
        if (background != null && minerals.size() < Math.max(8, opaque / 100)) {
            return new Result(0, 0.0F, minerals.size(), opaque, 0, Reason.TOO_FEW_SAMPLES);
        }
        List<double[]> centers = seeds(minerals);
        int[] assignments = new int[minerals.size()];
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            double[][] sums = new double[centers.size()][3];
            int[] counts = new int[centers.size()];
            for (int i = 0; i < minerals.size(); i++) {
                int nearest = nearest(minerals.get(i), centers);
                assignments[i] = nearest;
                counts[nearest]++;
                sums[nearest][0] += minerals.get(i)[0];
                sums[nearest][1] += minerals.get(i)[1];
                sums[nearest][2] += minerals.get(i)[2];
            }
            boolean changed = false;
            for (int c = 0; c < centers.size(); c++) {
                if (counts[c] == 0) {
                    continue;
                }
                double[] next = new double[]{
                        sums[c][0] / counts[c], sums[c][1] / counts[c], sums[c][2] / counts[c]};
                if (OreColorMath.distanceSquared(next, centers.get(c)) > 1.0E-10D) {
                    changed = true;
                }
                centers.set(c, next);
            }
            if (!changed) {
                break;
            }
        }

        int[] clusterCounts = new int[centers.size()];
        for (int assignment : assignments) {
            clusterCounts[assignment]++;
        }
        int dominant = 0;
        for (int c = 1; c < centers.size(); c++) {
            if (clusterCounts[c] > clusterCounts[dominant]) {
                dominant = c;
            }
        }
        int best = -1;
        double bestScore = -1.0D;
        for (int c = 0; c < centers.size(); c++) {
            if (clusterCounts[c] == 0) {
                continue;
            }
            double contrast = background == null
                    ? (c == dominant ? 0.0D
                            : Math.sqrt(OreColorMath.distanceSquared(centers.get(c), centers.get(dominant))))
                    : contrast(centers.get(c), background);
            if (background != null && contrast < MIN_CONTRAST) {
                continue;
            }
            double chroma = Math.sqrt(centers.get(c)[1] * centers.get(c)[1]
                    + centers.get(c)[2] * centers.get(c)[2]);
            double score = Math.sqrt(clusterCounts[c]) * (0.2D + Math.min(1.5D, contrast * 4.0D))
                    * (1.0D + Math.min(0.6D, chroma));
            if (score > bestScore || score == bestScore && best >= 0
                    && compare(centers.get(c), centers.get(best)) < 0) {
                best = c;
                bestScore = score;
            }
        }
        if (best < 0) {
            return new Result(0, 0.0F, minerals.size(), opaque, centers.size(), Reason.LOW_CONTRAST);
        }
        double contrast = background == null
                ? Math.max(0.0D, Math.sqrt(OreColorMath.distanceSquared(centers.get(best),
                        centers.get(dominant))))
                : contrast(centers.get(best), background);
        double fraction = (double) minerals.size() / Math.max(1, opaque);
        float confidence = (float) Math.max(0.0D, Math.min(1.0D,
                fraction * (background == null ? 0.60D : 0.40D + Math.min(0.60D, contrast * 4.0D))));
        Reason reason = background == null ? Reason.NO_BACKGROUND : Reason.CLUSTERED;
        return new Result(OreColorMath.displayColor(centers.get(best)), confidence,
                minerals.size(), opaque, centers.size(), reason);
    }

    public static double mineralFraction(SampleBuffer ore, @Nullable Grid background) {
        if (ore == null || ore.count() == 0) {
            return 0.0D;
        }
        int opaque = 0;
        int mineral = 0;
        for (int i = 0; i < ore.count(); i++) {
            int color = ore.argb()[i];
            if (OreColorMath.alpha(color) < 32) {
                continue;
            }
            opaque++;
            if (background == null || !background.matchesBackground(
                    OreColorMath.toOklab(color))) {
                mineral++;
            }
        }
        return opaque == 0 ? 0.0D : (double) mineral / opaque;
    }

    private static List<double[]> seeds(List<double[]> minerals) {
        Map<Integer, double[]> bins = new LinkedHashMap<>();
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (double[] lab : minerals) {
            int key = quantize(lab);
            bins.putIfAbsent(key, lab);
            counts.merge(key, 1, Integer::sum);
        }
        List<Integer> ordered = new ArrayList<>(bins.keySet());
        ordered.sort(Comparator.comparingInt((Integer key) -> -counts.get(key)).thenComparingInt(key -> key));
        List<double[]> centers = new ArrayList<>();
        for (Integer key : ordered) {
            double[] candidate = bins.get(key);
            boolean distinct = true;
            for (double[] center : centers) {
                if (OreColorMath.distanceSquared(candidate, center) < 0.0004D) {
                    distinct = false;
                    break;
                }
            }
            if (distinct) {
                centers.add(candidate);
            }
            if (centers.size() >= MAX_CLUSTERS) {
                break;
            }
        }
        if (centers.isEmpty()) {
            centers.add(new double[]{0.5D, 0.0D, 0.0D});
        }
        return centers;
    }

    private static int nearest(double[] value, List<double[]> centers) {
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < centers.size(); i++) {
            double distance = OreColorMath.distanceSquared(value, centers.get(i));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    private static double contrast(double[] center, @Nullable Grid background) {
        if (background == null) {
            return 0.15D;
        }
        double best = Double.MAX_VALUE;
        for (double[] color : background.palette()) {
            best = Math.min(best, OreColorMath.distanceSquared(center, color));
        }
        return best == Double.MAX_VALUE ? 0.15D : Math.sqrt(best);
    }

    private static int compare(double[] a, double[] b) {
        int result = Double.compare(a[0], b[0]);
        if (result != 0) {
            return result;
        }
        result = Double.compare(a[1], b[1]);
        return result != 0 ? result : Double.compare(a[2], b[2]);
    }

    private static int quantize(double[] lab) {
        int l = (int) Math.max(0, Math.min(7, Math.round((lab[0] + 0.5D) * 7.0D)));
        int a = (int) Math.max(0, Math.min(7, Math.round((lab[1] + 0.5D) * 7.0D)));
        int b = (int) Math.max(0, Math.min(7, Math.round((lab[2] + 0.5D) * 7.0D)));
        return (l << 6) | (a << 3) | b;
    }
}
