package me.xjqsh.lesraisinsarmor.client.renderer;

import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerPartVisibilityTest {
    private static final int ALL = PlayerModelPart.HEAD.bit() | PlayerModelPart.HAT.bit()
            | PlayerModelPart.BODY.bit() | PlayerModelPart.JACKET.bit()
            | PlayerModelPart.RIGHT_ARM.bit() | PlayerModelPart.RIGHT_SLEEVE.bit()
            | PlayerModelPart.LEFT_ARM.bit() | PlayerModelPart.LEFT_SLEEVE.bit()
            | PlayerModelPart.RIGHT_LEG.bit() | PlayerModelPart.RIGHT_PANTS.bit()
            | PlayerModelPart.LEFT_LEG.bit() | PlayerModelPart.LEFT_PANTS.bit();

    @Test
    void hideOnlyChangesVisiblePartsAndRestorePreservesThirdPartyHides() {
        PlayerModel<?> model = playerModel();
        model.jacket.visible = false;

        int applied = PlayerPartVisibility.hide(model, ALL);

        assertFalse(model.head.visible);
        assertFalse(model.body.visible);
        assertFalse(model.jacket.visible);
        assertTrue((applied & PlayerModelPart.HEAD.bit()) != 0);
        assertTrue((applied & PlayerModelPart.BODY.bit()) != 0);
        assertEquals(0, applied & PlayerModelPart.JACKET.bit());

        PlayerPartVisibility.restore(model, applied);

        assertTrue(model.head.visible);
        assertTrue(model.body.visible);
        assertFalse(model.jacket.visible);
    }

    @Test
    void repeatedHideAndNestedRestoreAreSafe() {
        PlayerModel<?> model = playerModel();
        int first = PlayerPartVisibility.hide(model,
                PlayerModelPart.HEAD.bit() | PlayerModelPart.BODY.bit());
        int second = PlayerPartVisibility.hide(model,
                PlayerModelPart.HEAD.bit() | PlayerModelPart.BODY.bit());

        assertTrue((first & PlayerModelPart.HEAD.bit()) != 0);
        assertEquals(0, second);

        PlayerPartVisibility.restore(model, second);
        assertFalse(model.head.visible);
        assertFalse(model.body.visible);

        PlayerPartVisibility.restore(model, first);
        assertTrue(model.head.visible);
        assertTrue(model.body.visible);
    }

    @Test
    void nonPlayerHumanoidIgnoresPlayerOnlyBits() {
        HumanoidModel<?> model = humanoidModel();
        int mask = PlayerModelPart.HEAD.bit() | PlayerModelPart.JACKET.bit()
                | PlayerModelPart.LEFT_SLEEVE.bit();

        int applied = PlayerPartVisibility.hide(model, mask);

        assertFalse(model.head.visible);
        assertTrue((applied & PlayerModelPart.HEAD.bit()) != 0);
        assertEquals(0, applied & PlayerModelPart.JACKET.bit());
        assertEquals(0, applied & PlayerModelPart.LEFT_SLEEVE.bit());

        PlayerPartVisibility.restore(model, applied);
        assertTrue(model.head.visible);
    }

    private static PlayerModel<?> playerModel() {
        Map<String, ModelPart> parts = new HashMap<>();
        for (String name : List.of("head", "hat", "body", "right_arm", "left_arm",
                "right_leg", "left_leg", "ear", "cloak", "left_sleeve", "right_sleeve",
                "left_pants", "right_pants", "jacket")) {
            parts.put(name, blankPart());
        }
        return new PlayerModel<>(new ModelPart(List.of(), parts), false);
    }

    private static HumanoidModel<?> humanoidModel() {
        Map<String, ModelPart> parts = new HashMap<>();
        for (String name : List.of("head", "hat", "body", "right_arm", "left_arm",
                "right_leg", "left_leg")) {
            parts.put(name, blankPart());
        }
        return new HumanoidModel<>(new ModelPart(List.of(), parts));
    }

    private static ModelPart blankPart() {
        return new ModelPart(List.of(), Map.of());
    }
}
