package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.OreColorMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreColorMathTest {
    @Test
    void nativeImageAbgrChannelOrderIsConvertedExplicitly() {
        assertEquals(0xFFFF0000, OreColorMath.abgrToArgb(0xFF0000FF));
        assertEquals(0xFF0000FF, OreColorMath.abgrToArgb(0xFFFF0000));
        assertEquals(0xFF00FF00, OreColorMath.abgrToArgb(0xFF00FF00));
    }

    @Test
    void oklabRoundTripKeepsPrimaryColoursClose() {
        for (int color : new int[]{0xFF000000, 0xFFFFFFFF, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF,
                0xFF7F7F7F, 0xFFE77C56}) {
            int roundTrip = OreColorMath.fromOklab(OreColorMath.toOklab(color));
            assertEquals(OreColorMath.red(color), OreColorMath.red(roundTrip), 1);
            assertEquals(OreColorMath.green(color), OreColorMath.green(roundTrip), 1);
            assertEquals(OreColorMath.blue(color), OreColorMath.blue(roundTrip), 1);
        }
    }

    @Test
    void displayBoostKeepsCoalDarkAndQuartzLight() {
        int coal = OreColorMath.displayColor(OreColorMath.toOklab(0xFF202020));
        int quartz = OreColorMath.displayColor(OreColorMath.toOklab(0xFFE8E0D0));
        assertTrue(OreColorMath.toOklab(coal)[0] > 0.2D);
        assertTrue(OreColorMath.toOklab(quartz)[0] > OreColorMath.toOklab(coal)[0]);
    }

    @Test
    void alphaAndArgbPackingAreStable() {
        int color = OreColorMath.argb(10, 20, 30);
        assertEquals(0xFF0A141E, color);
        assertEquals(0x800A141E, OreColorMath.withAlpha(color, 0x80));
    }
}
