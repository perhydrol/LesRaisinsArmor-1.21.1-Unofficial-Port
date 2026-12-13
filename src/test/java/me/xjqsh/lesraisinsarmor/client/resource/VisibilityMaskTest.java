package me.xjqsh.lesraisinsarmor.client.resource;

import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class VisibilityMaskTest {
    @Test
    void everyJsonNameResolvesAndBitsAreUnique() {
        Set<Integer> bits = new HashSet<>();
        for (PlayerModelPart part : PlayerModelPart.values()) {
            assertEquals(part, PlayerModelPart.byName(part.jsonName()));
            bits.add(part.bit());
        }
        assertEquals(PlayerModelPart.values().length, bits.size());
        assertNull(PlayerModelPart.byName("not_a_part"));
    }

    @Test
    void jsonParsingSkipsUnknownPartsAndKeepsReadableNames() {
        String json = """
                {
                  "helmet": {"hideParts": ["head", "hat", "not_a_part", "cloak"]},
                  "chestplate": {"hideParts": ["body"]},
                  "leggings": {"hideParts": ["left_leg", "right_leg"]}
                }
                """;
        ArmorRenderConfigManager.Visibility visibility = ArmorRenderConfigManager.parse(
                ResourceLocation.fromNamespaceAndPath("lrarmor", "test"),
                JsonParser.parseString(json).getAsJsonObject());

        assertEquals(PlayerModelPart.HEAD.bit() | PlayerModelPart.HAT.bit(),
                visibility.helmet());
        assertEquals(PlayerModelPart.BODY.bit(), visibility.chestplate());
        assertEquals(PlayerModelPart.LEFT_LEG.bit() | PlayerModelPart.RIGHT_LEG.bit(),
                visibility.leggings());
        assertEquals(0, visibility.boots());
    }

    @Test
    void lookupAliasesKeepBareNamesOnlyForTheModNamespace() {
        ArmorRenderConfigManager.Visibility visibility = new ArmorRenderConfigManager.Visibility(1,
                2, 3, 4);
        Map<String, ArmorRenderConfigManager.Visibility> modKeys = new HashMap<>();
        ArmorRenderConfigManager.addLookupKeys(modKeys,
                ResourceLocation.fromNamespaceAndPath("lrarmor", "medical"), visibility);
        assertSame(visibility, modKeys.get("lrarmor:medical"));
        assertSame(visibility, modKeys.get("medical"));

        Map<String, ArmorRenderConfigManager.Visibility> otherKeys = new HashMap<>();
        ArmorRenderConfigManager.addLookupKeys(otherKeys,
                ResourceLocation.fromNamespaceAndPath("othermod", "medical"), visibility);
        assertSame(visibility, otherKeys.get("othermod:medical"));
        assertNull(otherKeys.get("medical"));
    }

    @Test
    void slotMasksStayIndependent() {
        int head = PlayerModelPart.HEAD.bit() | PlayerModelPart.HAT.bit();
        int chest = PlayerModelPart.BODY.bit() | PlayerModelPart.JACKET.bit();
        ArmorRenderConfigManager.Visibility visibility = new ArmorRenderConfigManager.Visibility(head,
                chest, 0, 0);

        assertEquals(head, visibility.maskFor(EquipmentSlot.HEAD));
        assertEquals(chest, visibility.maskFor(EquipmentSlot.CHEST));
        assertEquals(0, visibility.maskFor(EquipmentSlot.LEGS));
        assertEquals(0, visibility.maskFor(EquipmentSlot.FEET));
        assertEquals(0, visibility.maskFor(EquipmentSlot.MAINHAND));
    }
}
