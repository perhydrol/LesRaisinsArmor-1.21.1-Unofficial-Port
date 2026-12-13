package me.xjqsh.lesraisinsarmor.test;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EffectSpecTest {
    @Test
    void missingIdDefaultsToTheTypePath() {
        EffectSpec spec = new EffectSpec(EffectTypes.ATTRIBUTE, "", Map.of());
        assertEquals("attribute", spec.key());
    }

    @Test
    void parameterMapIsDefensivelyCopied() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("amount", "2");
        EffectSpec spec = new EffectSpec(EffectTypes.ATTRIBUTE, "armor", params);
        params.put("amount", "99");
        assertEquals("2", spec.params().get("amount"));
    }

    @Test
    void duplicateKeysInsideOneDefinitionAreRejected() {
        List<EffectSpec> specs = new ArrayList<>();
        specs.add(new EffectSpec(EffectTypes.ATTRIBUTE, "a", Map.of()));
        specs.add(new EffectSpec(EffectTypes.RESCUE, "a", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> EffectSpec.validateList(specs, "test"));
    }

    @Test
    void codecAcceptsLegacyStringParameters() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "lrarmor:attribute");
        JsonObject params = new JsonObject();
        params.addProperty("attribute", "minecraft:generic.armor");
        params.addProperty("amount", "2");
        json.add("params", params);

        EffectSpec spec = EffectSpec.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(EffectTypes.ATTRIBUTE, spec.type());
        assertEquals("attribute", spec.key());
        assertEquals("2", spec.params().get("amount"));
    }

    @Test
    void invalidKeyIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new EffectSpec(EffectTypes.ATTRIBUTE, "Bad Key", Map.of()));
    }
}
