package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.OreColorAlgorithm;
import me.xjqsh.lesraisinsarmor.client.scan.OreColorMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreColorAlgorithmTest {
    @Test
    void backgroundGreyIsRemovedAndMineralColourSurvives() {
        int grey = 0xFF7F7F7F;
        int ore = 0xFFE02020;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                grey, grey, ore, ore, grey, ore, grey, ore,
                ore, ore, grey, ore, grey, ore, ore, ore
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(2, 2,
                new int[]{grey, grey, grey, grey}, 0.02D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertTrue(result.usable());
        assertEquals(OreColorAlgorithm.Reason.CLUSTERED, result.reason());
        assertTrue(OreColorMath.red(result.argb()) > OreColorMath.green(result.argb()));
        assertTrue(result.mineralSamples() >= 8);
    }

    @Test
    void neutralShadeVariationIsRemovedWithoutAnExactPaletteMatch() {
        int[] stone = {0xFF686868, 0xFF747474, 0xFF7F7F7F, 0xFF8F8F8F};
        int extraDarkGrey = 0xFF5C5C5C;
        int extraLightGrey = 0xFFA2A2A2;
        int red = 0xFFFF2020;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                extraDarkGrey, extraLightGrey, red, red, extraDarkGrey, extraLightGrey, red,
                red, extraDarkGrey, extraLightGrey, red, red, red, red, red, red
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(2, 2, stone, 0.02D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertTrue(result.usable(), result.toString());
        assertTrue(OreColorMath.red(result.argb()) > OreColorMath.green(result.argb()));
    }

    @Test
    void darkCoalClusterSurvivesTheNeutralHostEnvelope() {
        int grey = 0xFF7F7F7F;
        int coal = 0xFF252525;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                grey, grey, grey, grey, grey, grey, grey, grey,
                coal, coal, coal, coal, coal, coal, coal, coal
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(2, 2,
                new int[]{grey, grey, grey, grey}, 0.02D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertTrue(result.usable());
        assertTrue(OreColorMath.toOklab(result.argb())[0] < 0.4D);
    }

    @Test
    void lightQuartzClusterSurvivesTheNeutralHostEnvelope() {
        int grey = 0xFF7F7F7F;
        int quartz = 0xFFF0ECE0;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                grey, grey, grey, grey, grey, grey, grey, grey,
                quartz, quartz, quartz, quartz, quartz, quartz, quartz, quartz
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(2, 2,
                new int[]{grey, grey, grey, grey}, 0.02D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertTrue(result.usable(), result.toString());
        assertTrue(OreColorMath.toOklab(result.argb())[0] > 0.7D);
    }

    @Test
    void chromaticMineralInsideTheEnvelopeStillSurvives() {
        int grey = 0xFF7F7F7F;
        int beigeIron = 0xFFC8A060;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                grey, grey, grey, grey, grey, grey, grey, grey,
                beigeIron, beigeIron, beigeIron, beigeIron,
                beigeIron, beigeIron, beigeIron, beigeIron
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(2, 2,
                new int[]{grey, grey, grey, grey}, 0.02D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertTrue(result.usable(), result.toString());
        double[] lab = OreColorMath.toOklab(result.argb());
        assertTrue(Math.sqrt(lab[1] * lab[1] + lab[2] * lab[2]) >= 0.025D);
    }

    @Test
    void standaloneTextureKeepsPixelsWithoutBackground() {
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                0xFF202020, 0xFF404040, 0xFF606060, 0xFF808080,
                0xFFA0A0A0, 0xFFC0C0C0, 0xFFE0E0E0, 0xFFFFFFFF
        });
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, null);
        assertTrue(result.usable());
        assertEquals(OreColorAlgorithm.Reason.NO_BACKGROUND, result.reason());
    }

    @Test
    void transparentPixelsAreIgnored() {
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                0x00FF0000, 0x00FF0000, 0xFFFFFFFF, 0xFFFFFFFF,
                0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
                0xFFFFFFFF, 0xFFFFFFFF
        });
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, null);
        assertTrue(result.usable());
        assertEquals(8, result.opaqueSamples());
    }

    @Test
    void repeatedRunsAreDeterministic() {
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                0xFF101010, 0xFF202020, 0xFF303030, 0xFF404040,
                0xFF505050, 0xFF606060, 0xFF707070, 0xFF808080
        });
        int first = OreColorAlgorithm.pick(samples, null).argb();
        int second = OreColorAlgorithm.pick(samples, null).argb();
        assertEquals(first, second);
    }

    @Test
    void backgroundRemovedAllIsNotUsable() {
        int grey = 0xFF7F7F7F;
        OreColorAlgorithm.SampleBuffer samples = samples(new int[]{
                grey, grey, grey, grey, grey, grey, grey, grey
        });
        OreColorAlgorithm.Grid background = OreColorAlgorithm.Grid.of(1, 1,
                new int[]{grey}, 0.5D);
        OreColorAlgorithm.Result result = OreColorAlgorithm.pick(samples, background);
        assertEquals(OreColorAlgorithm.Reason.BACKGROUND_REMOVED_ALL, result.reason());
        assertTrue(!result.usable());
    }

    private static OreColorAlgorithm.SampleBuffer samples(int[] colors) {
        float[] u = new float[colors.length];
        float[] v = new float[colors.length];
        for (int i = 0; i < colors.length; i++) {
            u[i] = (i % 4) / 4.0F + 0.125F;
            v[i] = (i / 4) / 2.0F + 0.25F;
        }
        return new OreColorAlgorithm.SampleBuffer(colors, u, v, colors.length);
    }
}
