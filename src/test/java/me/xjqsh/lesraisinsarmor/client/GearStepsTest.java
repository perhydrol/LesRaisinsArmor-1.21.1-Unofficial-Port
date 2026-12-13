package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.config.ClientConfig;
import me.xjqsh.lesraisinsarmor.datagen.SuitDataProvider;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.GearVolume;
import me.xjqsh.lesraisinsarmor.equipment.RawArmor;
import me.xjqsh.lesraisinsarmor.equipment.WearerAbilities;
import me.xjqsh.lesraisinsarmor.test.TestDefinitions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GearStepsTest {
    @Test
    void volumeControlPreservesReleasedLevelsAndSilence() {
        float normal = volume("medical");
        float quiet = volume("sniper");
        assertEquals(0.128F, GearSteps.scaledVolume(normal, ClientConfig.DEFAULT_GEAR_VOLUME_PERCENT), 1e-6F);
        assertEquals(0.044F, GearSteps.scaledVolume(quiet, ClientConfig.DEFAULT_GEAR_VOLUME_PERCENT), 1e-6F);
        assertEquals(0F, GearSteps.scaledVolume(normal, 0));
        assertEquals(0.16F, GearSteps.scaledVolume(normal, 100), 1e-6F);
        assertEquals(0F, GearSteps.scaledVolume(volume("joker", "joker", "joker", "joker"), 100));
    }

    @Test
    void shuffleUsesEveryClipAndAvoidsBoundaryRepeats() {
        GearSteps steps = new GearSteps();
        ResourceLocation last = null;
        for (int round = 0; round < 100; round++) {
            Set<ResourceLocation> seen = new HashSet<>();
            for (int i = 0; i < 24; i++) {
                ResourceLocation current = steps.next().getLocation();
                assertNotEquals(last, current);
                assertTrue(seen.add(current));
                last = current;
            }
        }
    }

    @Test
    void onlyFullJokerRulesMuteEquippedWearersEvenWithoutActiveEffects() {
        assertEquals(0F, volume());
        assertEquals(0F, volume("joker", "joker", "joker", "joker"));
        assertEquals(0F, volume("joker_armed", "joker_armed", "joker", "joker"));
        float quiet = volume("sniper");
        assertTrue(quiet > 0 && quiet < volume("medical"));
        assertEquals(quiet, volume("joker_armed", "joker_armed"));
        assertEquals(quiet, volume("joker", "joker", "joker"));
    }

    private static float volume(String... series) {
        TestDefinitions definitions = new TestDefinitions();
        SuitDataProvider.defaults().forEach((id, rule) -> definitions.suit(id.getPath(), rule));
        List<RawArmor> items = new ArrayList<>();
        for (int i = 0; i < series.length; i++) {
            ArmorItem.Type slot = ArmorSlots.HUMANOID.get(i);
            String name = series[i] + "_" + slot.getName();
            definitions.armor(name, series[i], slot, List.of(), List.of());
            items.add(new RawArmor(slot, TestDefinitions.id(name), List.of()));
        }
        return GearVolume.resolve(EquipmentResolver.resolve(items, definitions), WearerAbilities.NONE);
    }
}
