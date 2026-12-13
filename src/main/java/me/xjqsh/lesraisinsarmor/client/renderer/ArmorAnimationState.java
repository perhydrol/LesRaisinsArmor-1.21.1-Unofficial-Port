package me.xjqsh.lesraisinsarmor.client.renderer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.NotNull;

import java.io.Reader;
import java.util.Map;
import java.util.Optional;

/**
 * Detects whether the currently active animation resource is a pure metadata file. This is checked
 * from raw pack data on every client reload, so a resource pack that adds real keyframes
 * automatically disables the static short-circuit.
 */
public final class ArmorAnimationState implements ResourceManagerReloadListener {
    public static final ResourceLocation ANIMATION_LOCATION = ResourceLocation.fromNamespaceAndPath(
            LesRaisinsArmor.MOD_ID, "animations/item/armor/default.animation.json");

    private static volatile boolean staticSafe;

    public static boolean isStaticSafe() {
        return staticSafe;
    }

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager resourceManager) {
        staticSafe = inspect(resourceManager);
    }

    private static boolean inspect(ResourceManager resourceManager) {
        Optional<Resource> resource = resourceManager.getResource(ANIMATION_LOCATION);
        if (resource.isEmpty()) {
            return false;
        }
        Resource source = resource.get();
        boolean safe = false;
        try (Reader reader = source.openAsReader()) {
            JsonElement root = JsonParser.parseReader(reader);
            if (root.isJsonObject()) {
                safe = inspectAnimations(root.getAsJsonObject());
            }
        } catch (Exception exception) {
            LesRaisinsArmor.LOGGER.warn("Unable to inspect armor animation resource {}",
                    ANIMATION_LOCATION, exception);
        }
        LesRaisinsArmor.LOGGER.info("Armor animation static eligibility: source={} safe={}",
                source.sourcePackId(), safe);
        return safe;
    }

    static boolean inspectAnimations(JsonObject root) {
        JsonElement animationsElement = root.get("animations");
        if (animationsElement == null || !animationsElement.isJsonObject()) {
            return false;
        }
        for (Map.Entry<String, JsonElement> entry : animationsElement.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonObject()
                    || hasAnimatedContent(entry.getValue().getAsJsonObject())) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAnimatedContent(JsonObject animation) {
        return nonEmpty(animation.get("bones")) || nonEmpty(animation.get("particles"))
                || nonEmpty(animation.get("sound_effects")) || nonEmpty(animation.get("timeline"));
    }

    private static boolean nonEmpty(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return false;
        }
        if (element.isJsonArray()) {
            return !element.getAsJsonArray().isEmpty();
        }
        if (element.isJsonObject()) {
            return !element.getAsJsonObject().isEmpty();
        }
        return true;
    }
}
