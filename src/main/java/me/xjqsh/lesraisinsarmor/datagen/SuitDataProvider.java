package me.xjqsh.lesraisinsarmor.datagen;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Writes the built-in {@code lrarmor:suit} registry entries. The generated files are ordinary data
 * pack entries and can be overridden; runtime effect resolution only reads the registry.
 */
public final class SuitDataProvider implements DataProvider {
    public static final ResourceLocation ATTACKER = id("attacker");
    public static final ResourceLocation SCOUT = id("scout");
    public static final ResourceLocation DEFENDER = id("defender");
    public static final ResourceLocation MEDICAL = id("medical");

    private final PackOutput output;

    public SuitDataProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (Map.Entry<ResourceLocation, SuitDefinition> entry : defaults().entrySet()) {
            JsonElement json = SuitDefinition.CODEC.encodeStart(JsonOps.INSTANCE, entry.getValue())
                    .getOrThrow();
            Path path = output.getOutputFolder().resolve(
                    "data/" + LesRaisinsArmor.MOD_ID + "/" + LesRaisinsArmor.MOD_ID + "/suit/"
                            + entry.getKey().getPath() + ".json");
            futures.add(DataProvider.saveStable(cache, json, path));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    public static Map<ResourceLocation, SuitDefinition> defaults() {
        Map<ResourceLocation, SuitDefinition> result = new LinkedHashMap<>();
        List<ArmorItem.Type> allParts = List.copyOf(ArmorSlots.HUMANOID);

        result.put(ATTACKER, new SuitDefinition(allParts, ArmorItem.Type.CHESTPLATE, List.of(
                attribute("toughness", "minecraft:generic.armor_toughness", "15", "add_value"),
                attribute("knockback_resistance", "minecraft:generic.knockback_resistance", "0.25", "add_value"))));
        result.put(SCOUT, new SuitDefinition(allParts, ArmorItem.Type.CHESTPLATE, List.of(
                attribute("movement_speed", "minecraft:generic.movement_speed", "0.025", "add_value"))));
        result.put(DEFENDER, new SuitDefinition(allParts, ArmorItem.Type.CHESTPLATE, List.of(
                attribute("movement_speed", "minecraft:generic.movement_speed", "-0.02", "add_value"),
                new EffectSpec(EffectTypes.DAMAGE_REDUCTION, "damage_reduction",
                        params("ratio", "0.15")))));
        result.put(MEDICAL, new SuitDefinition(allParts, ArmorItem.Type.CHESTPLATE, List.of(
                new EffectSpec(EffectTypes.RESCUE, "rescue",
                        params("threshold", "0.3", "cooldown_ticks", "600",
                                "regeneration_duration", "100", "regeneration_amplifier", "3")))));
        return Map.copyOf(result);
    }

    private static EffectSpec attribute(String key, String attribute, String amount, String operation) {
        return new EffectSpec(EffectTypes.ATTRIBUTE, key,
                params("attribute", attribute, "amount", amount, "operation", operation));
    }

    private static Map<String, String> params(String... values) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            result.put(values[i], values[i + 1]);
        }
        return result;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }

    @Override
    public String getName() {
        return "LR Armor suit definitions";
    }
}
