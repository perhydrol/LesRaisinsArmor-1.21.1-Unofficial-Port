package me.xjqsh.lesraisinsarmor.client.scan;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * User colour overrides and conservative known fallbacks. The override file is read once from
 * {@code config/lrarmor-ore-colors.json}; it accepts either a top-level map or a {@code colors}
 * object with block IDs mapped to {@code #RRGGBB}. Invalid entries are ignored.
 */
public final class OreColorOverrides {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("lrarmor-ore-colors.json");
    private static final Map<ResourceLocation, Integer> OVERRIDES = new LinkedHashMap<>();
    private static final Map<String, Integer> KNOWN = new LinkedHashMap<>();
    private static boolean loaded;

    static {
        KNOWN.put("coal", 0xFF4A4A4A);
        KNOWN.put("iron", 0xFFD8AF93);
        KNOWN.put("copper", 0xFFE77C56);
        KNOWN.put("gold", 0xFFF7D84A);
        KNOWN.put("redstone", 0xFFE32121);
        KNOWN.put("lapis", 0xFF2D4FD6);
        KNOWN.put("diamond", 0xFF4AE0D2);
        KNOWN.put("emerald", 0xFF2ECC71);
        KNOWN.put("quartz", 0xFFF3EEE4);
        KNOWN.put("ancient_debris", 0xFF6B4A4A);
        KNOWN.put("netherite", 0xFF6B4A4A);
        KNOWN.put("silver", 0xFFD0D0D8);
        KNOWN.put("tin", 0xFFB8C0C8);
        KNOWN.put("lead", 0xFF6B6B78);
        KNOWN.put("uranium", 0xFF4CAF50);
        KNOWN.put("osmium", 0xFF8FA7B8);
        KNOWN.put("zinc", 0xFF9AA79A);
        KNOWN.put("nickel", 0xFFB8B08A);
        KNOWN.put("platinum", 0xFFD8D8E8);
    }

    private OreColorOverrides() {
    }

    @Nullable
    public static Integer override(ResourceLocation blockId) {
        load();
        return OVERRIDES.get(blockId);
    }

    public static int fallback(ResourceLocation blockId) {
        String path = blockId.getPath().toLowerCase(Locale.ROOT);
        int bestLength = 0;
        int best = 0;
        for (Map.Entry<String, Integer> entry : KNOWN.entrySet()) {
            if (path.contains(entry.getKey()) && entry.getKey().length() > bestLength) {
                bestLength = entry.getKey().length();
                best = entry.getValue();
            }
        }
        return best == 0 ? OreColorService.FALLBACK_COLOR : best;
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) {
                return;
            }
            JsonObject object = root.getAsJsonObject();
            JsonObject colors = object.has("colors") && object.get("colors").isJsonObject()
                    ? object.getAsJsonObject("colors") : object;
            for (Map.Entry<String, JsonElement> entry : colors.entrySet()) {
                ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
                Integer parsed = parseColor(entry.getValue());
                if (id != null && parsed != null) {
                    OVERRIDES.put(id, parsed);
                }
            }
        } catch (Exception exception) {
            LesRaisinsArmor.LOGGER.warn("Ignoring invalid ore colour override file {}", FILE, exception);
        }
    }

    @Nullable
    private static Integer parseColor(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        String value = element.getAsString().trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.length() != 6 && value.length() != 8) {
            return null;
        }
        try {
            long parsed = Long.parseLong(value, 16);
            return value.length() == 6 ? 0xFF000000 | (int) parsed : (int) parsed;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
