package me.xjqsh.lesraisinsarmor.client.scan;

/**
 * Pure colour math for ore representative colours. NativeImage returns pixels in ABGR32 order
 * (alpha in the high byte, then blue, green, red), so all public inputs are converted explicitly.
 * The pure functions are unit-tested without a client.
 */
public final class OreColorMath {
    private OreColorMath() {
    }

    /** Expands a packed ABGR32 value into an opaque/semi-transparent ARGB value. */
    public static int abgrToArgb(int abgr) {
        int a = (abgr >>> 24) & 0xFF;
        int b = (abgr >>> 16) & 0xFF;
        int g = (abgr >>> 8) & 0xFF;
        int r = abgr & 0xFF;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    public static int red(int argb) {
        return (argb >>> 16) & 0xFF;
    }

    public static int green(int argb) {
        return (argb >>> 8) & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    public static double[] toOklab(int argb) {
        double r = srgbToLinear(red(argb) / 255.0);
        double g = srgbToLinear(green(argb) / 255.0);
        double b = srgbToLinear(blue(argb) / 255.0);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[]{
                0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        };
    }

    public static int fromOklab(double[] lab) {
        double l = lab[0] + 0.3963377774 * lab[1] + 0.2158037573 * lab[2];
        double m = lab[0] - 0.1055613458 * lab[1] - 0.0638541728 * lab[2];
        double s = lab[0] - 0.0894841775 * lab[1] - 1.2914855480 * lab[2];
        double l3 = l * l * l;
        double m3 = m * m * m;
        double s3 = s * s * s;
        double r = 4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3;
        double g = -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3;
        double b = -0.0041960863 * l3 - 0.7034186147 * m3 + 1.7076147010 * s3;
        return argb(linearToSrgb(r), linearToSrgb(g), linearToSrgb(b));
    }

    public static double distanceSquared(double[] a, double[] b) {
        double dl = a[0] - b[0];
        double da = a[1] - b[1];
        double db = a[2] - b[2];
        return dl * dl + da * da + db * db;
    }

    /** Adds a small lightness floor and chroma boost so low-saturation ores remain visible. */
    public static int displayColor(double[] lab) {
        double lightness = Math.max(0.28D, Math.min(0.92D, lab[0] * 1.12D + 0.03D));
        double a = lab[1] * 1.15D;
        double b = lab[2] * 1.15D;
        return fromOklab(new double[]{lightness, a, b});
    }

    public static int argb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int withAlpha(int argb, int alpha) {
        return (clamp(alpha) << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerp(int from, int to, double t) {
        double clamped = Math.max(0.0D, Math.min(1.0D, t));
        int r = (int) Math.round(red(from) + (red(to) - red(from)) * clamped);
        int g = (int) Math.round(green(from) + (green(to) - green(from)) * clamped);
        int b = (int) Math.round(blue(from) + (blue(to) - blue(from)) * clamped);
        return argb(r, g, b);
    }

    public static int opaqueCount(OreColorAlgorithm.SampleBuffer sample) {
        int count = 0;
        for (int i = 0; i < sample.count(); i++) {
            if (alpha(sample.argb()[i]) >= 32) {
                count++;
            }
        }
        return count;
    }

    public static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static double srgbToLinear(double value) {
        return value <= 0.04045D ? value / 12.92D : Math.pow((value + 0.055D) / 1.055D, 2.4D);
    }

    private static int linearToSrgb(double value) {
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        double encoded = clamped <= 0.0031308D
                ? 12.92D * clamped
                : 1.055D * Math.pow(clamped, 1.0D / 2.4D) - 0.055D;
        return clamp((int) Math.round(encoded * 255.0D));
    }
}
