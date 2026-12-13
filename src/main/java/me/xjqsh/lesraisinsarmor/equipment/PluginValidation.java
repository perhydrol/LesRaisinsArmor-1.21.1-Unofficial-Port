package me.xjqsh.lesraisinsarmor.equipment;

/**
 * Result of the shared plugin compatibility gate. A failure pauses the contribution or rejects an
 * install; it never deletes an installed item.
 */
public record PluginValidation(Status status, String detail) {
    public enum Status {
        OK,
        NO_ARMOR_DEFINITION,
        SLOT_NOT_AVAILABLE,
        NO_PLUGIN_DEFINITION,
        PLUGIN_INCOMPATIBLE,
        NOT_ALLOWED_BY_ARMOR,
        UNSUPPORTED_EFFECT,
        INVALID_EFFECT_PARAMS
    }

    public boolean ok() {
        return status == Status.OK;
    }

    public static PluginValidation valid() {
        return new PluginValidation(Status.OK, "");
    }

    public static PluginValidation fail(Status status, String detail) {
        return new PluginValidation(status, detail);
    }

    public String display() {
        return status == Status.OK ? "ok" : status.name().toLowerCase(java.util.Locale.ROOT) + ": " + detail;
    }
}
