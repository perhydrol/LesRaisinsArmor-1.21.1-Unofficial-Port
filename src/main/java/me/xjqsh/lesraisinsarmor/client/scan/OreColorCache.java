package me.xjqsh.lesraisinsarmor.client.scan;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Versioned persistent representative-colour cache. It stores only block IDs, fingerprints and
 * ARGB values. Writes use one background thread and an atomic temp-file replace; corruption or an
 * unwritable directory leaves the in-memory table usable.
 */
public final class OreColorCache {
    public static final int SCHEMA = 1;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Path FILE = FMLPaths.GAMEDIR.get()
            .resolve("lrarmor/cache/ore-colors-v1.json");
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "lrarmor-ore-color-cache");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicBoolean LOGGED_WRITE_FAILURE = new AtomicBoolean();
    private static final AtomicBoolean LOGGED_READ_FAILURE = new AtomicBoolean();

    private OreColorCache() {
    }

    public record Loaded(List<String> packs, Map<ResourceLocation, OreColorEntry> entries) {
        public Loaded {
            packs = packs == null ? List.of() : List.copyOf(packs);
            entries = entries == null ? Map.of() : Map.copyOf(entries);
        }

        public static Loaded empty() {
            return new Loaded(List.of(), Map.of());
        }
    }

    public static Loaded load() {
        if (!Files.isRegularFile(FILE)) {
            return Loaded.empty();
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonElement rootElement = JsonParser.parseReader(reader);
            if (!rootElement.isJsonObject()) {
                return Loaded.empty();
            }
            JsonObject root = rootElement.getAsJsonObject();
            if (root.get("schema").getAsInt() != SCHEMA
                    || root.get("algorithm").getAsInt() != OreColorAlgorithm.VERSION) {
                return Loaded.empty();
            }
            List<String> packs = new ArrayList<>();
            for (JsonElement pack : root.getAsJsonArray("packs")) {
                packs.add(pack.getAsString());
            }
            Map<ResourceLocation, OreColorEntry> entries = new LinkedHashMap<>();
            for (JsonElement element : root.getAsJsonArray("entries")) {
                OreColorEntry entry = parseEntry(element);
                if (entry != null) {
                    entries.put(ResourceLocation.parse(entry.blockId()), entry);
                }
            }
            return new Loaded(packs, entries);
        } catch (IOException | RuntimeException exception) {
            if (LOGGED_READ_FAILURE.compareAndSet(false, true)) {
                LesRaisinsArmor.LOGGER.warn("Ignoring unreadable ore colour cache {}", FILE, exception);
            }
            return Loaded.empty();
        }
    }

    public static CompletableFuture<Void> save(List<String> packs, Collection<OreColorEntry> entries) {
        List<String> packCopy = List.copyOf(packs);
        List<OreColorEntry> entryCopy = List.copyOf(entries);
        return CompletableFuture.runAsync(() -> write(packCopy, entryCopy), WRITER);
    }

    private static void write(List<String> packs, List<OreColorEntry> entries) {
        JsonObject root = new JsonObject();
        root.addProperty("schema", SCHEMA);
        root.addProperty("algorithm", OreColorAlgorithm.VERSION);
        JsonArray packArray = new JsonArray();
        packs.forEach(packArray::add);
        root.add("packs", packArray);
        JsonArray entryArray = new JsonArray();
        for (OreColorEntry entry : entries) {
            entryArray.add(encodeEntry(entry));
        }
        root.add("entries", entryArray);
        Path temp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // Best-effort cleanup; the write failure below is already logged.
            }
            if (LOGGED_WRITE_FAILURE.compareAndSet(false, true)) {
                LesRaisinsArmor.LOGGER.warn("Could not write ore colour cache {}", FILE, exception);
            }
        }
    }

    private static JsonObject encodeEntry(OreColorEntry entry) {
        JsonObject object = new JsonObject();
        object.addProperty("block", entry.blockId());
        object.addProperty("model", entry.modelHash());
        object.addProperty("background", entry.backgroundId());
        object.addProperty("background_hash", entry.backgroundHash());
        object.addProperty("argb", entry.argb());
        object.addProperty("confidence", entry.confidence());
        object.addProperty("reason", entry.reason());
        JsonArray sprites = new JsonArray();
        for (OreColorEntry.SpriteDigest digest : entry.sprites()) {
            JsonObject sprite = new JsonObject();
            sprite.addProperty("name", digest.name());
            sprite.addProperty("width", digest.width());
            sprite.addProperty("height", digest.height());
            sprite.addProperty("frames", digest.frames());
            sprite.addProperty("hash", digest.contentHash());
            sprites.add(sprite);
        }
        object.add("sprites", sprites);
        return object;
    }

    private static OreColorEntry parseEntry(JsonElement element) {
        if (!element.isJsonObject()) {
            return null;
        }
        try {
            JsonObject object = element.getAsJsonObject();
            List<OreColorEntry.SpriteDigest> sprites = new ArrayList<>();
            for (JsonElement sprite : object.getAsJsonArray("sprites")) {
                JsonObject value = sprite.getAsJsonObject();
                sprites.add(new OreColorEntry.SpriteDigest(value.get("name").getAsString(),
                        value.get("width").getAsInt(), value.get("height").getAsInt(),
                        value.get("frames").getAsInt(), value.get("hash").getAsString()));
            }
            return new OreColorEntry(object.get("block").getAsString(), OreColorAlgorithm.VERSION,
                    object.get("model").getAsString(), sprites,
                    object.get("background").getAsString(),
                    object.get("background_hash").getAsString(),
                    object.get("argb").getAsInt(), object.get("confidence").getAsFloat(),
                    object.get("reason").getAsString());
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
