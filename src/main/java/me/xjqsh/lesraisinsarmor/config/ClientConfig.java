package me.xjqsh.lesraisinsarmor.config;

import me.xjqsh.lesraisinsarmor.client.scan.ScanRenderMode;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only presentation options. Kept separate from gameplay common config. */
public final class ClientConfig {
    public static final int DEFAULT_GEAR_VOLUME_PERCENT = 80;
    public static final boolean DEFAULT_HUD_ENABLED = true;
    public static final HudAnchor DEFAULT_HUD_ANCHOR = HudAnchor.ABOVE_EXPERIENCE;
    public static final int DEFAULT_HUD_OFFSET_X = 0;
    public static final int DEFAULT_HUD_OFFSET_Y = 0;
    public static final double DEFAULT_HUD_SCALE = 1.0D;
    public static final boolean DEFAULT_HUD_ONLY_WHEN_ACTIVE = false;

    public static ModConfigSpec.IntValue gearVolumePercent;
    public static ModConfigSpec.EnumValue<ScanRenderMode> scanRenderMode;

    public static ModConfigSpec.BooleanValue hudEnabled;
    public static ModConfigSpec.EnumValue<HudAnchor> hudAnchor;
    public static ModConfigSpec.IntValue hudOffsetX;
    public static ModConfigSpec.IntValue hudOffsetY;
    public static ModConfigSpec.DoubleValue hudScale;
    public static ModConfigSpec.BooleanValue hudOnlyWhenActive;

    private ClientConfig() {
    }

    public static ModConfigSpec init() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("audio");
        gearVolumePercent = builder.comment(
                        "Armor movement volume in percent. 0 mutes gear, 100 restores the original volume.",
                        "Does not change footsteps or override silent suits.")
                .defineInRange("gearVolumePercent", DEFAULT_GEAR_VOLUME_PERCENT, 0, 100);
        builder.pop();

        builder.push("scan");
        scanRenderMode = builder.comment(
                        "Ore scan presentation. AUTO: outline only while an Iris shader pack is active, "
                                + "full otherwise. FULL: always draw textured surfaces after the world "
                                + "composite. OUTLINE_ONLY: colored outlines only.")
                .defineEnum("renderMode", ScanRenderMode.AUTO);
        builder.pop();

        builder.push("abilityHud");
        hudEnabled = builder.comment("Show the active-ability HUD. Disabling it never changes the key or ore highlights.")
                .define("enabled", DEFAULT_HUD_ENABLED);
        hudAnchor = builder.comment("HUD anchor. HOTBAR_RIGHT is a legacy alias for ABOVE_EXPERIENCE.")
                .defineEnum("anchor", DEFAULT_HUD_ANCHOR);
        hudOffsetX = builder.comment("Horizontal offset applied after anchoring.")
                .defineInRange("offsetX", DEFAULT_HUD_OFFSET_X, -2000, 2000);
        hudOffsetY = builder.comment("Vertical offset applied after anchoring.")
                .defineInRange("offsetY", DEFAULT_HUD_OFFSET_Y, -2000, 2000);
        hudScale = builder.comment("HUD scale in the range 0.5 to 2.0.")
                .defineInRange("scale", DEFAULT_HUD_SCALE, 0.5D, 2.0D);
        hudOnlyWhenActive = builder.comment(
                        "Only show entries while waiting, cooling down, showing a result or showing feedback.")
                .define("onlyWhenActive", DEFAULT_HUD_ONLY_WHEN_ACTIVE);
        builder.pop();
        return builder.build();
    }

    /** Called by the client-only reset command; the config file is written by the config system. */
    public static void resetHud() {
        if (hudEnabled == null) {
            return;
        }
        hudEnabled.set(DEFAULT_HUD_ENABLED);
        hudAnchor.set(DEFAULT_HUD_ANCHOR);
        hudOffsetX.set(DEFAULT_HUD_OFFSET_X);
        hudOffsetY.set(DEFAULT_HUD_OFFSET_Y);
        hudScale.set(DEFAULT_HUD_SCALE);
        hudOnlyWhenActive.set(DEFAULT_HUD_ONLY_WHEN_ACTIVE);
    }

    public enum HudAnchor {
        ABOVE_EXPERIENCE,
        HOTBAR_RIGHT,
        HOTBAR_LEFT,
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }
}
