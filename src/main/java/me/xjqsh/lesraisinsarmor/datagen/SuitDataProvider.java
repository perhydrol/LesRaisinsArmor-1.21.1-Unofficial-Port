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
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Writes the built-in {@code lrarmor:suit} registry entries. The generated files are ordinary data
 * pack entries and can be overridden; runtime effect resolution only reads the registry.
 *
 * <p>Mixed rules list their accepted appearance suits per slot. Their priority and exclusive group
 * make the highest-tier complete rule replace lower tiers instead of stacking rewards.</p>
 */
public final class SuitDataProvider implements DataProvider {
    public static final ResourceLocation CHEMICAL_MIXED = id("chemical_mixed");
    public static final ResourceLocation ARMORED_CHEMICAL = id("armored_chemical");
    public static final ResourceLocation ATTACKER = id("attacker");
    public static final ResourceLocation SCOUT = id("scout");
    public static final ResourceLocation DEFENDER = id("defender");
    public static final ResourceLocation MEDICAL = id("medical");
    public static final ResourceLocation SNIPER = id("sniper");
    public static final ResourceLocation ATF = id("atf");
    public static final ResourceLocation ATF_VEST = id("atf_vest");
    public static final ResourceLocation DEA = id("dea");
    public static final ResourceLocation DEA_ARMED = id("dea_armed");
    public static final ResourceLocation FBI = id("fbi");
    public static final ResourceLocation FBI_ARMED = id("fbi_armed");
    public static final ResourceLocation IRS = id("irs");
    public static final ResourceLocation JOKER = id("joker");
    public static final ResourceLocation JOKER_ARMED_PAIR = id("joker_armed_pair");
    public static final ResourceLocation JOKER_MIXED = id("joker_mixed");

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

        // Chemical family: mixed four-piece uses the basic reward; the armored four-piece replaces it.
        result.put(CHEMICAL_MIXED, rule(allParts, ArmorItem.Type.CHESTPLATE, 10, "chemical",
                mixedChemicalAccepts(),
                damageReduction("bullet_reduction", bulletReward("chemical_mixed"), bullet()),
                effectImmunity("sealed", "minecraft:poison", "minecraft:nausea",
                        "spore:mycelium_ef"),
                attribute("burn_time", "minecraft:generic.burning_time", "0.15",
                        "add_multiplied_base")));
        result.put(ARMORED_CHEMICAL, rule(allParts, ArmorItem.Type.CHESTPLATE, 20, "chemical",
                armoredChemicalAccepts(),
                damageReduction("bullet_reduction", bulletReward("armored_chemical"), bullet()),
                effectImmunity("sealed", "minecraft:poison", "minecraft:nausea",
                        "minecraft:hunger", "spore:mycelium_ef", "spore:starvation",
                        "spore:corrosion", "spore:biled", "spore:madness", "spore:uneasy",
                        "spore:marker", "spore:ignitable"),
                damageReduction("magic_reduction", "0.15", category("magic")),
                damageVulnerability("fire_vulnerability", "0.15", category("fire"))));

        result.put(ATTACKER, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("attacker"), bullet()),
                attribute("movement_speed", "minecraft:generic.movement_speed", "0.10",
                        "add_multiplied_base"),
                attribute("toughness", "minecraft:generic.armor_toughness", "4", "add_value"),
                attribute("knockback_resistance", "minecraft:generic.knockback_resistance", "0.20",
                        "add_value"),
                exhaustion("sprint_metabolism", "1.0", "1.30")));
        result.put(DEFENDER, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("defender"), bullet()),
                damageReduction("damage_reduction", "0.15", null),
                damageVulnerability("fall_vulnerability", "0.25", category("fall")),
                attribute("movement_speed", "minecraft:generic.movement_speed", "-0.05",
                        "add_multiplied_base")));
        result.put(SCOUT, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("scout"), bullet()),
                attribute("movement_speed", "minecraft:generic.movement_speed", "0.25",
                        "add_multiplied_base"),
                attribute("step_height", "minecraft:generic.step_height", "0.5", "add_value")));
        result.put(SNIPER, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("sniper"), bullet()),
                visibility("hidden", "0.75", "40", "0.35"),
                exposure("exposure", "100", "true", "true")));
        result.put(MEDICAL, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("medical"), bullet()),
                rescue("rescue", "0.3", "600", "100", "3")));
        result.put(ATF, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("atf"), bullet()),
                damageReduction("fire_reduction", "0.25", category("fire")),
                attribute("burn_time", "minecraft:generic.burning_time", "-0.25",
                        "add_multiplied_base")));
        result.put(ATF_VEST, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("atf_vest"), bullet()),
                damageReduction("explosion_reduction", "0.35", category("explosion")),
                attribute("knockback_resistance", "minecraft:generic.knockback_resistance", "0.20",
                        "add_value"),
                damageVulnerability("fall_vulnerability", "0.15", category("fall"))));
        result.put(DEA, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("dea"), bullet()),
                effectImmunity("dea_immunity", "minecraft:poison", "minecraft:nausea")));
        result.put(DEA_ARMED, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("dea_armed"), bullet()),
                effectImmunity("dea_armed_immunity", "minecraft:nausea"),
                effectDuration("dea_duration", "0.60", "minecraft:poison", "minecraft:weakness",
                        "minecraft:slowness", "minecraft:blindness")));
        result.put(FBI, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("fbi"), bullet()),
                damageReduction("damage_reduction", "0.05", null)));
        result.put(FBI_ARMED, rule(allParts, ArmorItem.Type.CHESTPLATE, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("fbi_armed"), bullet()),
                damageReduction("projectile_reduction", "0.25", category("projectile")),
                damageVulnerability("magic_vulnerability", "0.10", category("magic"))));
        result.put(IRS, rule(allParts, ArmorItem.Type.HELMET, 0, "",
                Map.of(),
                damageReduction("bullet_reduction", bulletReward("irs"), bullet()),
                attribute("luck", "minecraft:generic.luck", "1", "add_value"),
                attribute("mining_speed", "minecraft:player.block_break_speed", "0.10",
                        "add_multiplied_base"),
                scan("scan")));

        // Joker family: the armed pair is a low-tier rule, normal four-piece and mixed four-piece
        // replace it. Only the complete normal and mixed rules get the full bullet reward.
        result.put(JOKER_ARMED_PAIR, rule(List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE),
                ArmorItem.Type.CHESTPLATE, 10, "joker",
                armedJokerAccepts(),
                attribute("sneaking_speed", "minecraft:player.sneaking_speed", "0.10", "add_value"),
                stepSilence("step_silence", true),
                exposure("exposure", "100", "true", "true")));
        result.put(JOKER, rule(allParts, ArmorItem.Type.CHESTPLATE, 20, "joker",
                jokerAccepts(),
                damageReduction("bullet_reduction", bulletReward("joker"), bullet()),
                attribute("sneaking_speed", "minecraft:player.sneaking_speed", "0.30", "add_value"),
                stepSilence("step_silence", false),
                exposure("exposure", "100", "false", "true")));
        result.put(JOKER_MIXED, rule(allParts, ArmorItem.Type.CHESTPLATE, 30, "joker",
                mixedJokerAccepts(),
                damageReduction("bullet_reduction", bulletReward("joker_mixed"), bullet()),
                attribute("sneaking_speed", "minecraft:player.sneaking_speed", "0.35", "add_value"),
                stepSilence("step_silence", false),
                attribute("fall_reduction", "minecraft:generic.fall_damage_multiplier", "-0.15",
                        "add_multiplied_base"),
                exposure("exposure", "100", "true", "true")));

        return Map.copyOf(result);
    }

    private static SuitDefinition rule(List<ArmorItem.Type> required, ArmorItem.Type carrier, int priority,
            String group, Map<ArmorItem.Type, List<ResourceLocation>> accepts, EffectSpec... effects) {
        return new SuitDefinition(required, carrier, List.of(effects), accepts, priority, group);
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> mixedChemicalAccepts() {
        List<ResourceLocation> suits = List.of(id("chemical_protective"), id("armored_chemical"));
        return accepts(ArmorSlots.HUMANOID, suits);
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> armoredChemicalAccepts() {
        return accepts(ArmorSlots.HUMANOID, List.of(id("armored_chemical")));
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> armedJokerAccepts() {
        return accepts(List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE),
                List.of(id("joker_armed")));
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> jokerAccepts() {
        return accepts(ArmorSlots.HUMANOID, List.of(id("joker")));
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> mixedJokerAccepts() {
        Map<ArmorItem.Type, List<ResourceLocation>> result = new EnumMap<>(ArmorItem.Type.class);
        List<ResourceLocation> armed = List.of(id("joker_armed"));
        List<ResourceLocation> normal = List.of(id("joker"));
        result.put(ArmorItem.Type.HELMET, armed);
        result.put(ArmorItem.Type.CHESTPLATE, armed);
        result.put(ArmorItem.Type.LEGGINGS, normal);
        result.put(ArmorItem.Type.BOOTS, normal);
        return Map.copyOf(result);
    }

    private static Map<ArmorItem.Type, List<ResourceLocation>> accepts(List<ArmorItem.Type> parts,
            List<ResourceLocation> suits) {
        Map<ArmorItem.Type, List<ResourceLocation>> result = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type part : parts) {
            result.put(part, suits);
        }
        return Map.copyOf(result);
    }

    private static EffectSpec attribute(String key, String attribute, String amount, String operation) {
        return new EffectSpec(EffectTypes.ATTRIBUTE, key,
                params("attribute", attribute, "amount", amount, "operation", operation));
    }

    private static EffectSpec damageReduction(String key, String ratio, String filterParam) {
        Map<String, String> params = params("ratio", ratio);
        if (filterParam != null) {
            params.put("category", filterParam);
        }
        return new EffectSpec(EffectTypes.DAMAGE_REDUCTION, key, params);
    }

    private static EffectSpec damageVulnerability(String key, String ratio, String category) {
        return new EffectSpec(EffectTypes.DAMAGE_VULNERABILITY, key,
                params("ratio", ratio, "category", category));
    }

    private static EffectSpec effectImmunity(String key, String... effects) {
        return new EffectSpec(EffectTypes.EFFECT_IMMUNITY, key, params("effects", String.join(",", effects)));
    }

    private static EffectSpec effectDuration(String key, String multiplier, String... effects) {
        return new EffectSpec(EffectTypes.EFFECT_DURATION, key,
                params("multiplier", multiplier, "effects", String.join(",", effects)));
    }

    private static EffectSpec stepSilence(String key, boolean sneakOnly) {
        return new EffectSpec(EffectTypes.STEP_SILENCE, key, params("sneak_only", Boolean.toString(sneakOnly)));
    }

    private static EffectSpec visibility(String key, String multiplier, String stillTicks,
            String stillMultiplier) {
        return new EffectSpec(EffectTypes.VISIBILITY, key,
                params("multiplier", multiplier, "still_ticks", stillTicks,
                        "still_multiplier", stillMultiplier));
    }

    private static EffectSpec exposure(String key, String ticks, String onAttack, String onHurt) {
        return new EffectSpec(EffectTypes.EXPOSURE, key,
                params("ticks", ticks, "on_attack", onAttack, "on_hurt", onHurt));
    }

    private static EffectSpec scan(String key) {
        return new EffectSpec(EffectTypes.SCAN, key, Map.of());
    }

    private static EffectSpec exhaustion(String key, String general, String sprint) {
        return new EffectSpec(EffectTypes.EXHAUSTION, key, params("general", general, "sprint", sprint));
    }

    private static EffectSpec rescue(String key, String threshold, String cooldown, String duration,
            String amplifier) {
        return new EffectSpec(EffectTypes.RESCUE, key,
                params("threshold", threshold, "cooldown_ticks", cooldown,
                        "regeneration_duration", duration, "regeneration_amplifier", amplifier));
    }

    private static String bulletReward(String ruleId) {
        return BulletAllocation.format(BulletAllocation.fullRatio(ruleId));
    }

    private static String bullet() {
        return "bullet";
    }

    private static String category(String category) {
        return category;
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
