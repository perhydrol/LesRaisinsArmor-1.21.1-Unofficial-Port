package me.xjqsh.lesraisinsarmor.scan;

/**
 * Domain failure reasons for scan requests and jobs. Network adapters map these values by meaning
 * to their own protocol enum; the numeric order of this enum is never put on the wire.
 */
public enum ScanFailure {
    DISABLED,
    BUSY,
    NO_ABILITY,
    COOLDOWN,
    DURABILITY,
    INVALIDATED,
    TIMEOUT,
    CANCELLED,
    STATE_FAILED,
    DIMENSION,
    DEATH,
    EQUIPMENT_CHANGED,
    INCOMPATIBLE,
    RESULT_UNAVAILABLE
}
