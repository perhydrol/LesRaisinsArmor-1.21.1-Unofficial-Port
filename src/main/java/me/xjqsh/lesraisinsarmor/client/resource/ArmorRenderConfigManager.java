package me.xjqsh.lesraisinsarmor.client.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.resource.data.PlayerModelPart;
import me.xjqsh.lesraisinsarmor.util.LocUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads armor_display JSON into per-suit, per-slot bit masks. The file remains human readable; all
 * enum lookups, validation and bit composition happen once per resource reload.
 */
public final class ArmorRenderConfigManager implements ResourceManagerReloadListener {
    private static final String DIRECTORY = "armor_display";
    private static final String[] SLOT_KEYS = { "helmet", "chestplate", "leggings", "boots" };
    private static ArmorRenderConfigManager instance;

    private Map<String, Visibility> visibilityBySuit = Map.of();

    private ArmorRenderConfigManager() {
    }

    public static ArmorRenderConfigManager getInstance() {
        if (instance == null) {
            instance = new ArmorRenderConfigManager();
        }
        return instance;
    }

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager manager) {
        Map<String, Visibility> next = new HashMap<>();
        manager.listResources(DIRECTORY, location -> location.getPath().endsWith(".json"))
                .forEach((location, resource) -> {
                    try (Reader reader = resource.openAsReader()) {
                        JsonElement root = JsonParser.parseReader(reader);
                        if (!root.isJsonObject()) {
                            warn(location, "root", "expected a JSON object");
                            return;
                        }
                        Visibility visibility = parse(location, root.getAsJsonObject());
                        ResourceLocation suitId = LocUtil.fromFile(location, DIRECTORY);
                        if (suitId == null) {
                            warn(location, "file", "expected path " + DIRECTORY + "/<suit>.json");
                            return;
                        }
                        addLookupKeys(next, suitId, visibility);
                    } catch (Exception exception) {
                        warn(location, "file", exception.getClass().getSimpleName() + ": "
                                + exception.getMessage());
                    }
                });
        this.visibilityBySuit = Map.copyOf(next);
    }

    @Nullable
    public Visibility getVisibility(@Nullable String suit) {
        return suit == null ? null : this.visibilityBySuit.get(suit);
    }

    static void addLookupKeys(Map<String, Visibility> target, ResourceLocation suitId,
            Visibility visibility) {
        target.put(suitId.toString(), visibility);
        if (suitId.getNamespace().equals(LesRaisinsArmor.MOD_ID)) {
            target.put(suitId.getPath(), visibility);
        }
    }

    static Visibility parse(ResourceLocation file, JsonObject root) {
        int[] masks = new int[SLOT_KEYS.length];
        for (int index = 0; index < SLOT_KEYS.length; index++) {
            String slot = SLOT_KEYS[index];
            JsonElement element = root.get(slot);
            if (element == null || element.isJsonNull()) {
                continue;
            }
            if (!element.isJsonObject()) {
                warn(file, slot, "expected an object");
                continue;
            }
            JsonElement hideParts = element.getAsJsonObject().get("hideParts");
            if (hideParts == null || hideParts.isJsonNull()) {
                continue;
            }
            if (!hideParts.isJsonArray()) {
                warn(file, slot, "hideParts must be an array");
                continue;
            }
            masks[index] = parseMask(file, slot, hideParts.getAsJsonArray());
        }
        return new Visibility(masks[0], masks[1], masks[2], masks[3]);
    }

    private static int parseMask(ResourceLocation file, String slot, JsonArray parts) {
        int mask = 0;
        for (JsonElement element : parts) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                warn(file, slot, "hideParts entries must be strings");
                continue;
            }
            String name = element.getAsString();
            PlayerModelPart part = PlayerModelPart.byName(name);
            if (part == null) {
                warn(file, slot, "unknown part '" + name + "'");
                continue;
            }
            if (part == PlayerModelPart.CLOAK) {
                warn(file, slot, "'cloak' has no renderable model part and is ignored");
                continue;
            }
            mask |= part.bit();
        }
        return mask;
    }

    private static void warn(ResourceLocation file, String slot, String reason) {
        LesRaisinsArmor.LOGGER.warn("Invalid armor display config {} ({}): {}", file, slot, reason);
    }

    public record Visibility(int helmet, int chestplate, int leggings, int boots) {
        public int maskFor(EquipmentSlot slot) {
            return switch (slot) {
                case HEAD -> this.helmet;
                case CHEST -> this.chestplate;
                case LEGS -> this.leggings;
                case FEET -> this.boots;
                default -> 0;
            };
        }
    }
}
