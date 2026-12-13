package me.xjqsh.lesraisinsarmor.client.resource.data;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Stable JSON names for armor_display hideParts. The ordinal is not part of the file format; it is
 * only used to build the compiled visibility bit mask.
 */
public enum PlayerModelPart {
    HEAD("head"),
    HAT("hat"),
    BODY("body"),
    JACKET("jacket"),
    RIGHT_ARM("right_arm"),
    RIGHT_SLEEVE("right_sleeve"),
    LEFT_ARM("left_arm"),
    LEFT_SLEEVE("left_sleeve"),
    RIGHT_LEG("right_leg"),
    RIGHT_PANTS("right_pants"),
    LEFT_LEG("left_leg"),
    LEFT_PANTS("left_pants"),
    CLOAK("cloak");

    private static final Map<String, PlayerModelPart> BY_NAME = new HashMap<>();

    static {
        for (PlayerModelPart part : values()) {
            BY_NAME.put(part.jsonName, part);
        }
    }

    private final String jsonName;

    PlayerModelPart(String jsonName) {
        this.jsonName = jsonName;
    }

    public String jsonName() {
        return this.jsonName;
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    @Nullable
    public static PlayerModelPart byName(String name) {
        return BY_NAME.get(name);
    }
}
