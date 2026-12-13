package me.xjqsh.lesraisinsarmor.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Generates the 62 armor recipes and the reinforced plate recipe with vanilla shaped recipes and
 * automatic recipe advancements. The legacy JSON directory is the input so patterns, materials and
 * result IDs remain one authoritative source during the migration.
 */
public final class ArmorRecipeProvider extends RecipeProvider {
    public static final String LEGACY_DIRECTORY_PROPERTY = "lrarmor.legacyRecipeDir";
    private static final Path DEFAULT_LEGACY_DIRECTORY = Path.of("src", "main", "legacy", "recipe_data");

    private final Map<String, JsonObject> legacy;

    public ArmorRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
        this.legacy = loadLegacy();
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        Set<String> signatures = new HashSet<>();
        List<String> names = new ArrayList<>(legacy.keySet());
        names.sort(Comparator.naturalOrder());
        for (String name : names) {
            JsonObject json = legacy.get(name);
            String signature = signature(json);
            if (!signatures.add(signature)) {
                throw new IllegalStateException("Duplicate normalized recipe " + name + ": " + signature);
            }
            build(output, name, json);
        }
    }

    private void build(RecipeOutput output, String name, JsonObject json) {
        JsonObject result = json.getAsJsonObject("result");
        ResourceLocation resultId = parseId(result.get("id").getAsString(), name);
        int count = result.has("count") ? result.get("count").getAsInt() : 1;
        Item item = BuiltInRegistries.ITEM.get(resultId);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("Recipe result is not registered: " + resultId);
        }
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, item, count);
        JsonArray pattern = json.getAsJsonArray("pattern");
        for (JsonElement row : pattern) {
            builder.pattern(row.getAsString());
        }

        CriterionChoice criterion = null;
        for (Map.Entry<String, JsonElement> key : json.getAsJsonObject("key").entrySet()) {
            if (key.getKey().length() != 1) {
                throw new IllegalStateException("Recipe key must be one character in " + name);
            }
            char symbol = key.getKey().charAt(0);
            JsonObject value = key.getValue().getAsJsonObject();
            if (value.has("tag")) {
                ResourceLocation tagId = parseId(value.get("tag").getAsString(), name);
                TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
                builder.define(symbol, tag);
                if (criterion == null) {
                    criterion = new CriterionChoice(tag, null);
                }
            } else if (value.has("item")) {
                ResourceLocation itemId = parseId(value.get("item").getAsString(), name);
                Item ingredient = BuiltInRegistries.ITEM.get(itemId);
                if (ingredient == null || ingredient == net.minecraft.world.item.Items.AIR) {
                    throw new IllegalStateException("Recipe ingredient is not registered: " + itemId);
                }
                builder.define(symbol, ingredient);
                if (criterion == null) {
                    criterion = new CriterionChoice(null, ingredient);
                }
            } else {
                throw new IllegalStateException("Recipe key has neither item nor tag in " + name);
            }
        }
        if (criterion == null) {
            throw new IllegalStateException("Recipe has no key entries in " + name);
        }
        if (criterion.tag() != null) {
            builder.unlockedBy("has_material", has(criterion.tag()));
        } else {
            builder.unlockedBy("has_material", has(criterion.item()));
        }
        builder.save(output, ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, name));
    }

    private static String signature(JsonObject json) {
        StringBuilder builder = new StringBuilder();
        for (JsonElement row : json.getAsJsonArray("pattern")) {
            builder.append(row.getAsString()).append('/');
        }
        json.getAsJsonObject("key").entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> builder.append(entry.getKey()).append('=')
                        .append(entry.getValue()).append(';'));
        builder.append("=>").append(json.getAsJsonObject("result"));
        return builder.toString();
    }

    private static ResourceLocation parseId(String raw, String name) {
        ResourceLocation id = raw.indexOf(':') >= 0 ? ResourceLocation.tryParse(raw)
                : ResourceLocation.tryParse("minecraft:" + raw);
        if (id == null) {
            throw new IllegalStateException("Invalid resource id " + raw + " in recipe " + name);
        }
        return id;
    }

    private static Map<String, JsonObject> loadLegacy() {
        Path directory = Path.of(System.getProperty(LEGACY_DIRECTORY_PROPERTY,
                DEFAULT_LEGACY_DIRECTORY.toString()));
        if (!Files.isDirectory(directory)) {
            throw new IllegalStateException("Legacy recipe directory does not exist: "
                    + directory.toAbsolutePath());
        }
        Map<String, JsonObject> result = new LinkedHashMap<>();
        try (var stream = Files.list(directory)) {
            for (Path path : stream.filter(file -> file.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    JsonElement element = JsonParser.parseReader(reader);
                    if (!element.isJsonObject()) {
                        throw new IllegalStateException("Recipe file is not an object: " + path);
                    }
                    String name = path.getFileName().toString();
                    result.put(name.substring(0, name.length() - ".json".length()),
                            element.getAsJsonObject());
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read legacy recipes " + directory, exception);
        }
        return result;
    }

    private record CriterionChoice(TagKey<Item> tag, Item item) {
    }
}
