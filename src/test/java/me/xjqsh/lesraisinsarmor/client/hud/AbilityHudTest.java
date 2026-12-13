package me.xjqsh.lesraisinsarmor.client.hud;

import me.xjqsh.lesraisinsarmor.config.ClientConfig.HudAnchor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilityHudTest {
    @Test
    void centersLegacyAndNewAnchorsAboveStatusBars() {
        for (double scale : new double[]{0.5, 1, 2}) {
            for (boolean result : new boolean[]{false, true}) {
                var layout = AbilityHud.buildLayout(351, 240, scale, HudAnchor.ABOVE_EXPERIENCE,
                        0, 0, result, 79);
                assertEquals(layout, AbilityHud.buildLayout(351, 240, scale, HudAnchor.HOTBAR_RIGHT,
                        0, 0, result, 79));
                assertTrue(Math.abs(layout.x() * 2 + layout.width() * scale - 351) < 2);
                assertEquals(140, layout.y() + (int) Math.ceil(layout.height() * scale));
            }
        }
    }
}
