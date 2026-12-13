package me.xjqsh.lesraisinsarmor.data;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Normalizes the suit names used by armor definitions. Existing data packs use bare names such as
 * {@code medical}; new data packs may use a full {@code namespace:path} identifier.
 */
public final class SuitId {
    private SuitId() {
    }

    @Nullable
    public static ResourceLocation tryParse(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.indexOf(':') >= 0
                ? ResourceLocation.tryParse(raw)
                : ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, raw);
    }

    public static ResourceLocation parse(String raw) {
        ResourceLocation id = tryParse(raw);
        if (id == null) {
            throw new IllegalArgumentException("Invalid suit id: " + raw);
        }
        return id;
    }
}
