package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.data.ModTags;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Runtime colour table owner. Extraction samples are copied from the client atlas on the client
 * thread; clustering runs on the shared background executor; publication is a single immutable
 * map swap on the client thread. Scan, tick and render paths only perform a map lookup.
 */
public final class OreColorService {
    public static final int FALLBACK_COLOR = 0xFFFFD54A;
    private static final long RETRY_DELAY_MILLIS = 5_000L;

    private static volatile Map<Block, Integer> byBlock = new java.util.HashMap<>();
    private static Map<ResourceLocation, OreColorEntry> entries = Map.of();
    private static OreColorCache.Loaded loaded = OreColorCache.Loaded.empty();
    private static boolean dirty = true;
    private static boolean rebuilding;
    private static boolean modelsReady;
    private static int generation;
    private static boolean initialized;
    private static long retryAfterMillis;

    private OreColorService() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        loaded = OreColorCache.load();
        Map<ResourceLocation, Integer> preload = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, OreColorEntry> entry : loaded.entries().entrySet()) {
            if (validColor(entry.getValue().argb())) {
                preload.put(entry.getKey(), entry.getValue().argb());
            }
        }
        publish(preload);
        dirty = true;
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void onModelsBaked() {
        modelsReady = true;
        dirty = true;
    }

    public static void onResourceReload() {
        generation++;
        rebuilding = false;
        dirty = true;
        retryAfterMillis = 0L;
        publish(Map.of());
    }

    public static void tick() {
        if (dirty && !rebuilding && modelsReady && Util.getMillis() >= retryAfterMillis) {
            dirty = false;
            try {
                rebuild();
            } catch (RuntimeException exception) {
                LesRaisinsArmor.LOGGER.warn("Could not rebuild ore colour table", exception);
                rebuilding = false;
                dirty = true;
                retryAfterMillis = Util.getMillis() + RETRY_DELAY_MILLIS;
            }
        }
    }

    public static int colorFor(BlockState state) {
        Integer color = byBlock.get(state.getBlock());
        if (color != null) {
            return color;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        Integer override = OreColorOverrides.override(id);
        int fallback = override != null ? override : OreColorOverrides.fallback(id);
        if (!validColor(fallback)) {
            fallback = FALLBACK_COLOR;
        }
        byBlock.put(state.getBlock(), fallback);
        return fallback;
    }

    private static void rebuild() {
        if (rebuilding) {
            return;
        }
        rebuilding = true;
        int taskGeneration = ++generation;
        List<Block> blocks = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTag(ModTags.ORES).ifPresent(holders -> {
            for (Holder<Block> holder : holders) {
                blocks.add(holder.value());
            }
        });
        List<OreColorExtractor.Prepared> misses = new ArrayList<>();
        Map<ResourceLocation, Integer> nextColors = new LinkedHashMap<>();
        Map<ResourceLocation, OreColorEntry> nextEntries = new LinkedHashMap<>();
        OreColorExtractor.BackgroundLibrary library;
        try {
            library = OreColorExtractor.backgroundLibrary();
        } catch (RuntimeException exception) {
            LesRaisinsArmor.LOGGER.warn("Could not build ore colour background library", exception);
            failRebuild(taskGeneration);
            return;
        }
        int reused = 0;
        for (Block block : blocks) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            long start = RenderProfiler.begin(ProfileSession.Probe.ORE_COLOR_EXTRACT);
            OreColorExtractor.Prepared prepared;
            try {
                prepared = OreColorExtractor.prepare(block.defaultBlockState(), library);
            } catch (RuntimeException exception) {
                LesRaisinsArmor.LOGGER.debug("Could not prepare ore colour for {}", id, exception);
                prepared = null;
            } finally {
                RenderProfiler.end(ProfileSession.Probe.ORE_COLOR_EXTRACT, start);
            }
            if (prepared == null) {
                nextColors.put(id, fallback(id));
                continue;
            }
            OreColorEntry cached = loaded.entries().get(id);
            if (matches(cached, prepared)) {
                nextColors.put(id, cached.argb());
                nextEntries.put(id, cached);
                reused++;
                RenderProfiler.recordOreColor(true, false, 0);
            } else {
                misses.add(prepared);
                nextColors.put(id, fallback(id));
                int sampleCount = prepared.samples().stream()
                        .mapToInt(OreColorAlgorithm.SampleBuffer::count).sum();
                RenderProfiler.recordOreColor(false, false, sampleCount);
            }
        }
        publish(nextColors);
        if (misses.isEmpty()) {
            publishEntries(taskGeneration, nextColors, nextEntries);
            return;
        }
        CompletableFuture<Void> task = CompletableFuture.runAsync(() -> {
            Map<ResourceLocation, OreColorEntry> built = new LinkedHashMap<>();
            Map<ResourceLocation, Integer> builtColors = new LinkedHashMap<>(nextColors);
            for (OreColorExtractor.Prepared prepared : misses) {
                long start = RenderProfiler.begin(ProfileSession.Probe.ORE_COLOR_CLUSTER);
                OreColorAlgorithm.Result result;
                try {
                    result = prepared.pick();
                } catch (RuntimeException exception) {
                    LesRaisinsArmor.LOGGER.debug(
                            "Could not cluster ore colour for {}", prepared.blockId(), exception);
                    result = null;
                } finally {
                    RenderProfiler.end(ProfileSession.Probe.ORE_COLOR_CLUSTER, start);
                }
                if (result == null) {
                    continue;
                }
                int color = result.usable() && result.confidence() >= 0.08F
                        ? result.argb() : fallback(prepared.blockId());
                builtColors.put(prepared.blockId(), color);
                if (result.usable() && result.confidence() >= 0.08F) {
                    built.put(prepared.blockId(), new OreColorEntry(prepared.blockId().toString(),
                            OreColorAlgorithm.VERSION, prepared.modelHash(), prepared.digests(),
                            prepared.backgroundId(), prepared.backgroundHash(), color,
                            result.confidence(), result.reason().name()));
                }
            }
            Minecraft.getInstance().execute(() -> {
                if (taskGeneration != generation) {
                    return;
                }
                Map<ResourceLocation, OreColorEntry> merged = new LinkedHashMap<>(nextEntries);
                merged.putAll(built);
                publishEntries(taskGeneration, builtColors, merged);
            });
        }, Util.backgroundExecutor());
        task.whenComplete((ignored, error) -> {
            if (error != null) {
                LesRaisinsArmor.LOGGER.warn("Ore colour clustering task failed", error);
                Minecraft.getInstance().execute(() -> failRebuild(taskGeneration));
            }
        });
    }

    private static void publishEntries(int taskGeneration, Map<ResourceLocation, Integer> nextColors,
            Map<ResourceLocation, OreColorEntry> nextEntries) {
        if (taskGeneration != generation) {
            return;
        }
        try {
            publish(nextColors);
            entries = Map.copyOf(nextEntries);
            loaded = new OreColorCache.Loaded(currentPacks(), nextEntries);
            OreColorCache.save(currentPacks(), entries.values());
            RenderProfiler.recordOreColor(false, true, 0);
        } catch (RuntimeException exception) {
            LesRaisinsArmor.LOGGER.warn("Could not publish ore colour entries", exception);
            failRebuild(taskGeneration);
        } finally {
            rebuilding = false;
        }
    }

    private static void failRebuild(int taskGeneration) {
        if (taskGeneration != generation) {
            return;
        }
        rebuilding = false;
        dirty = true;
        retryAfterMillis = Util.getMillis() + RETRY_DELAY_MILLIS;
    }

    private static void publish(Map<ResourceLocation, Integer> next) {
        Map<ResourceLocation, Integer> colorCopy = Map.copyOf(next);
        Map<Block, Integer> blockCopy = new java.util.HashMap<>();
        for (Map.Entry<ResourceLocation, Integer> entry : colorCopy.entrySet()) {
            Block block = BuiltInRegistries.BLOCK.get(entry.getKey());
            if (block != null) {
                blockCopy.put(block, entry.getValue());
            }
        }
        byBlock = blockCopy;
    }

    private static boolean matches(@Nullable OreColorEntry cached, OreColorExtractor.Prepared prepared) {
        return cached != null
                && cached.algorithm() == OreColorAlgorithm.VERSION
                && cached.modelHash().equals(prepared.modelHash())
                && cached.sprites().equals(prepared.digests())
                && cached.backgroundId().equals(prepared.backgroundId())
                && cached.backgroundHash().equals(prepared.backgroundHash())
                && validColor(cached.argb());
    }

    private static int fallback(ResourceLocation blockId) {
        Integer override = OreColorOverrides.override(blockId);
        return override != null ? override : OreColorOverrides.fallback(blockId);
    }

    private static boolean validColor(int argb) {
        return (argb >>> 24) == 0xFF;
    }

    private static List<String> currentPacks() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getResourcePackRepository() == null) {
            return List.of();
        }
        return minecraft.getResourcePackRepository().getSelectedPacks().stream()
                .map(Pack::getId)
                .toList();
    }
}
