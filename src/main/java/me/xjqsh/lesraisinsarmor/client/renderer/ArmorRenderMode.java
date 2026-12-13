package me.xjqsh.lesraisinsarmor.client.renderer;

import java.util.Locale;

/**
 * Experimental GeckoLib animation strategy switch. Read once per client process so that animation
 * managers cannot be partially created under one mode and reused under another.
 * <p>
 * This enum intentionally references no client-only Minecraft type; it is safe to resolve from the
 * item class if GeckoLib asks for controllers outside a physical client.
 */
public enum ArmorRenderMode {
    FULL("full"),
    NO_CONTROLLER("no_controller"),
    STATIC("static");

    public static final String PROPERTY = "lrarmor.renderMode";

    private static final ArmorRenderMode CURRENT = read();

    private final String id;

    ArmorRenderMode(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public static ArmorRenderMode current() {
        return CURRENT;
    }

    private static ArmorRenderMode read() {
        String raw = System.getProperty(PROPERTY);
        if (raw == null || raw.isBlank()) {
            return FULL;
        }
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "no_controller" -> NO_CONTROLLER;
            case "static" -> STATIC;
            default -> FULL;
        };
    }
}
