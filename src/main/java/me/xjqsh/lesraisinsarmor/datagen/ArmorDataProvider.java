package me.xjqsh.lesraisinsarmor.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;

/**
 * Expands the legacy per-suit source files into the item-keyed {@code lrarmor:armor} data map.
 * Only registered items are emitted; extra legacy parts are reported and skipped.
 */
public final class ArmorDataProvider implements DataProvider {
    public static final String LEGACY_DIRECTORY_PROPERTY = "lrarmor.legacyArmorDir";
    private static final Path DEFAULT_LEGACY_DIRECTORY = Path.of("src", "main", "legacy", "armor_data");
    private static final String IRON_INGOT = "minecraft:iron_ingot";
    private static final Set<String> REPAIR_ALIASES = Set.of("minecraft:iron");

    private final PackOutput output;

    public ArmorDataProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Map<String, JsonObject> legacy = loadLegacy();
        JsonObject values = new JsonObject();
        Set<String> consumed = new HashSet<>();
        Set<String> errors = new TreeSet<>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof LrArmorItem armor)) {
                continue;
            }
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            String suit = armor.getDefaultSuitIdf();
            String slot = armor.getType().getName();
            JsonObject suitObject = legacy.get(suit);
            if (suitObject == null) {
                errors.add("Missing legacy suit file for " + itemId + " (" + suit + ".json)");
                continue;
            }
            JsonElement partElement = suitObject.get(slot);
            if (partElement == null || !partElement.isJsonObject()) {
                errors.add("Missing legacy part " + slot + " for " + itemId);
                continue;
            }
            consumed.add(suit + "/" + slot);
            JsonObject definition = buildDefinition(itemId, suit, armor.getType(), partElement.getAsJsonObject());
            values.add(itemId.toString(), definition);
        }

        for (Map.Entry<String, JsonObject> entry : legacy.entrySet()) {
            for (String slot : entry.getValue().keySet()) {
                if (!consumed.contains(entry.getKey() + "/" + slot)) {
                    LesRaisinsArmor.LOGGER.warn(
                            "Legacy armor part {}/{} has no registered item and was skipped",
                            entry.getKey(), slot);
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Armor data generation failed:\n  " + String.join("\n  ", errors));
        }

        JsonObject root = new JsonObject();
        root.add("values", values);
        Path path = output.getOutputFolder().resolve("data/lrarmor/data_maps/item/armor.json");
        return DataProvider.saveStable(cache, root, path);
    }

    private JsonObject buildDefinition(ResourceLocation itemId, String suit, ArmorItem.Type type,
            JsonObject part) {
        int defense = intField(part, "defense", 0, itemId);
        float toughness = floatField(part, "toughness", 0.0F, itemId);
        float knockbackResistance = floatField(part, "knockbackResistance", 0.0F, itemId);
        int enchantmentValue = intField(part, "enchantmentValue", 5, itemId);
        int maxDurability = intField(part, "maxDurability", 128, itemId);
        if (defense < 0 || enchantmentValue < 0 || maxDurability <= 0
                || !Float.isFinite(toughness) || toughness < 0
                || !Float.isFinite(knockbackResistance) || knockbackResistance < 0) {
            throw new IllegalStateException("Invalid armor numeric values for " + itemId);
        }

        JsonObject definition = new JsonObject();
        definition.addProperty("suit", suit);
        definition.addProperty("slot", type.getName());
        definition.addProperty("defense", defense);
        definition.addProperty("toughness", toughness);
        definition.addProperty("knockback_resistance", knockbackResistance);
        definition.addProperty("enchantment_value", enchantmentValue);
        definition.addProperty("max_durability", maxDurability);

        String sound = stringField(part, "sound", "minecraft:item.armor.equip_leather");
        ResourceLocation soundId = ResourceLocation.tryParse(sound);
        if (soundId == null || !BuiltInRegistries.SOUND_EVENT.containsKey(soundId)) {
            throw new IllegalStateException("Invalid equip sound " + sound + " for " + itemId);
        }
        definition.addProperty("equip_sound", sound);

        JsonElement repair = part.get("repairIngredient");
        if (repair != null && !repair.isJsonNull()) {
            definition.add("repair_ingredient", normalizeRepair(repair, itemId));
        }

        JsonArray slots = new JsonArray();
        JsonElement configuredSlots = part.get("pluginSlots");
        if (configuredSlots != null && configuredSlots.isJsonArray()) {
            configuredSlots.getAsJsonArray().forEach(slot -> {
                if (!slot.isJsonPrimitive() || !slot.getAsJsonPrimitive().isString()) {
                    throw new IllegalStateException("Invalid plugin slot for " + itemId);
                }
                slots.add(slot.getAsString());
            });
        } else {
            slots.add("main");
        }
        definition.add("plugin_slots", slots);

        JsonArray mergedEffects = new JsonArray();
        JsonElement effects = part.get("effects");
        if (effects != null && !effects.isJsonNull()) {
            if (!effects.isJsonArray()) {
                throw new IllegalStateException("Armor effects must be an array for " + itemId);
            }
            for (JsonElement effect : effects.getAsJsonArray()) {
                var parsed = me.xjqsh.lesraisinsarmor.effect.EffectSpec.CODEC
                        .parse(com.mojang.serialization.JsonOps.INSTANCE, effect);
                var spec = parsed.result().orElseThrow(() -> new IllegalStateException(
                        "Invalid armor effect for " + itemId + ": " + parsed.error()
                                .map(error -> error.message()).orElse("unknown error")));
                if (!me.xjqsh.lesraisinsarmor.effect.EffectTypes.supports(spec.type())) {
                    throw new IllegalStateException("Unknown armor effect type " + spec.type()
                            + " for " + itemId);
                }
                var resolved = me.xjqsh.lesraisinsarmor.effect.EffectTypes.resolve(spec);
                if (resolved.error().isPresent()) {
                    throw new IllegalStateException("Invalid armor effect for " + itemId + ": "
                            + resolved.error().get().message());
                }
                mergedEffects.add(effect);
            }
        }
        addBulletEffect(mergedEffects, suit, type);
        if (!mergedEffects.isEmpty()) {
            definition.add("effects", mergedEffects);
        }
        JsonElement whitelist = part.get("pluginWhitelist");
        if (whitelist != null && !whitelist.isJsonNull()) {
            definition.add("plugin_whitelist", whitelist);
        }
        return definition;
    }

    /**
     * Adds the per-piece share of the suit's bullet target unless the legacy input already declares
     * a bullet effect. Keeping this in data generation makes every part self-contained, so mixed
     * suits inherit the correct per-piece protection instead of relying on the full-set reward.
     */
    private static void addBulletEffect(JsonArray effects, String suit, ArmorItem.Type type) {
        double ratio = BulletAllocation.partRatio(suit, type);
        if (ratio <= 0.0D) {
            return;
        }
        for (JsonElement effect : effects) {
            if (effect.isJsonObject()) {
                JsonObject object = effect.getAsJsonObject();
                if (object.has("id") && "bullet".equals(object.get("id").getAsString())) {
                    return;
                }
            }
        }
        JsonObject params = new JsonObject();
        params.addProperty("ratio", BulletAllocation.format(ratio));
        params.addProperty("category", "bullet");
        JsonObject effect = new JsonObject();
        effect.addProperty("type", me.xjqsh.lesraisinsarmor.effect.EffectTypes.DAMAGE_REDUCTION.toString());
        effect.addProperty("id", "bullet");
        effect.add("params", params);
        effects.add(effect);
    }

    private JsonElement normalizeRepair(JsonElement repair, ResourceLocation itemId) {
        if (repair.isJsonObject() && repair.getAsJsonObject().has("item")) {
            String value = repair.getAsJsonObject().get("item").getAsString();
            for (String alias : REPAIR_ALIASES) {
                if (alias.equals(value)) {
                    LesRaisinsArmor.LOGGER.warn(
                            "Rewriting legacy repair ingredient {} to {} for {}",
                            value, IRON_INGOT, itemId);
                    JsonObject replaced = new JsonObject();
                    replaced.addProperty("item", IRON_INGOT);
                    return replaced;
                }
            }
            ResourceLocation repairId = ResourceLocation.tryParse(value);
            if (repairId == null || !BuiltInRegistries.ITEM.containsKey(repairId)) {
                throw new IllegalStateException("Invalid repair ingredient " + value + " for " + itemId);
            }
        }
        return repair;
    }

    private Map<String, JsonObject> loadLegacy() {
        Map<String, JsonObject> result = new HashMap<>();
        Path legacyDirectory = Path.of(System.getProperty(LEGACY_DIRECTORY_PROPERTY, DEFAULT_LEGACY_DIRECTORY.toString()));
        if (!Files.isDirectory(legacyDirectory)) {
            throw new IllegalStateException("Legacy armor directory does not exist: "
                    + legacyDirectory.toAbsolutePath());
        }
        try (var stream = Files.list(legacyDirectory)) {
            for (Path path : stream.filter(file -> file.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    JsonElement element = JsonParser.parseReader(reader);
                    if (!element.isJsonObject()) {
                        throw new IllegalStateException("Legacy armor file is not an object: " + path);
                    }
                    String name = path.getFileName().toString();
                    result.put(name.substring(0, name.length() - ".json".length()), element.getAsJsonObject());
                } catch (IOException | RuntimeException exception) {
                    throw new IllegalStateException("Failed to read legacy armor file " + path, exception);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to list legacy armor directory " + legacyDirectory, exception);
        }
        return result;
    }

    private static int intField(JsonObject object, String field, int fallback, ResourceLocation itemId) {
        JsonElement element = object.get(field);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        try {
            return element.getAsInt();
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Invalid int field " + field + " for " + itemId, exception);
        }
    }

    private static float floatField(JsonObject object, String field, float fallback, ResourceLocation itemId) {
        JsonElement element = object.get(field);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        try {
            return element.getAsFloat();
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Invalid float field " + field + " for " + itemId, exception);
        }
    }

    private static String stringField(JsonObject object, String field, String fallback) {
        JsonElement element = object.get(field);
        return element == null || element.isJsonNull() ? fallback : element.getAsString();
    }

    @Override
    public String getName() {
        return "LR Armor data maps";
    }
}
