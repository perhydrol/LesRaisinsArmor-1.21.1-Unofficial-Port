package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class EffectSourceTest {
    @Test
    void pluginStateKeyBelongsToThePluginStackNotThePluginSlot() {
        EffectSource.Plugin first = new EffectSource.Plugin(ArmorItem.Type.CHESTPLATE, "main",
                TestDefinitions.id("medical_chestplate"), TestDefinitions.id("scan_plugin"), "scan");
        EffectSource.Plugin moved = new EffectSource.Plugin(ArmorItem.Type.LEGGINGS, "aux",
                TestDefinitions.id("medical_leggings"), TestDefinitions.id("scan_plugin"), "scan");
        assertEquals("plugin/scan", first.stateKey());
        assertEquals(first.stateKey(), moved.stateKey());
        assertNotEquals(first.stableKey(), moved.stableKey());
    }

    @Test
    void innateStateKeyDoesNotLeakBetweenArmorModels() {
        EffectSource.Innate helmet = new EffectSource.Innate(ArmorItem.Type.HELMET,
                TestDefinitions.id("irs_helmet"), "scan");
        EffectSource.Innate chest = new EffectSource.Innate(ArmorItem.Type.CHESTPLATE,
                TestDefinitions.id("irs_chestplate"), "scan");
        assertEquals(helmet.stateKey(), chest.stateKey());
        assertNotEquals(helmet.stableKey(), chest.stableKey());
    }
}
