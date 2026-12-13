package me.xjqsh.lesraisinsarmor.client.renderer;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmorAnimationStateTest {
    private static boolean inspect(String json) {
        return ArmorAnimationState.inspectAnimations(
                JsonParser.parseString(json).getAsJsonObject());
    }

    @Test
    void metadataOnlyAnimationIsStaticSafe() {
        assertTrue(inspect("""
                {"animations":{"misc.idle":{"loop":true,"animation_length":1.0}}}
                """));
    }

    @Test
    void emptyBonesObjectRemainsStaticSafe() {
        assertTrue(inspect("""
                {"animations":{"misc.idle":{"loop":true,"bones":{}}}}
                """));
    }

    @Test
    void boneKeyframesDisableStaticShortCircuit() {
        assertFalse(inspect("""
                {"animations":{"misc.idle":{"bones":{"armorHead":{"rotation":{}}}}}}
                """));
    }

    @Test
    void particlesSoundAndTimelineDisableStaticShortCircuit() {
        assertFalse(inspect("""
                {"animations":{"misc.idle":{"particles":[{"effect":"smoke"}]}}}
                """));
        assertFalse(inspect("""
                {"animations":{"misc.idle":{"sound_effects":[{"effect":"step"}]}}}
                """));
        assertFalse(inspect("""
                {"animations":{"misc.idle":{"timeline":{"0.0":"event"}}}}
                """));
    }

    @Test
    void missingOrMalformedAnimationsAreNotSafe() {
        assertFalse(inspect("{}"));
        assertFalse(inspect("{\"animations\":[]}"));
        assertFalse(inspect("{\"animations\":{\"misc.idle\":\"not_an_object\"}}"));
    }
}
