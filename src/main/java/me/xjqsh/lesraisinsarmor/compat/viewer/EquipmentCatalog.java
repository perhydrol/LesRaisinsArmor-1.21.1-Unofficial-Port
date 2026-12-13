package me.xjqsh.lesraisinsarmor.compat.viewer;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.EffectDescriptions;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentDefinitions;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.MinecraftEquipmentDefinitions;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidation;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidator;
import me.xjqsh.lesraisinsarmor.equipment.RawArmor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Immutable, registry-derived query directory shared by the static tooltip and both recipe viewers.
 * It scans the item registry once per data generation and never reads a player or a live loadout.
 *
 * <p>Suit pages keep per-slot candidate lists instead of enumerating the Cartesian product. A
 * single representative combination is checked with the real resolver so priority replacement and
 * mixed-suit rules use the same rules as gameplay.</p>
 */
public final class EquipmentCatalog {
    public static final String PLUGIN_COMPATIBILITY = "plugin_compatibility";
    public static final String SUIT_RULES = "suit_rules";
    public static final String ABILITY_SOURCES = "ability_sources";

    private static final HexFormat HEX = HexFormat.of();
    private static final Object CACHE_LOCK = new Object();
    @Nullable
    private static EquipmentCatalog cached;
    @Nullable
    private static RegistryAccess cachedAccess;
    private static int cacheGeneration;
    private static int cachedGeneration;

    private final EquipmentDefinitions definitions;
    @Nullable
    private final RegistryAccess registries;
    private final List<CatalogItem> items;
    private final Map<ResourceLocation, CatalogItem> byId;
    private final Map<ResourceLocation, EnumMap<ArmorItem.Type, List<ResourceLocation>>> armorBySuitSlot;
    private final List<CatalogItem> pluginItems;
    private final List<String> problems = new ArrayList<>();

    @Nullable
    private List<PluginCompatibilityRecord> pluginCompatibility;
    @Nullable
    private List<SuitRuleRecord> suitRules;
    @Nullable
    private List<AbilityRecord> abilities;
    private int pluginPairCount;

    public EquipmentCatalog(EquipmentDefinitions definitions, List<CatalogItem> items) {
        this(definitions, items, null);
    }

    public EquipmentCatalog(EquipmentDefinitions definitions, List<CatalogItem> items,
            @Nullable RegistryAccess registries) {
        this.definitions = definitions;
        this.registries = registries;
        List<CatalogItem> sorted = new ArrayList<>(items == null ? List.of() : items);
        sorted.sort(Comparator.comparing(item -> item.id().toString()));
        this.items = List.copyOf(sorted);
        Map<ResourceLocation, CatalogItem> map = new LinkedHashMap<>();
        for (CatalogItem item : this.items) {
            map.put(item.id(), item);
        }
        this.byId = Collections.unmodifiableMap(map);

        Map<ResourceLocation, EnumMap<ArmorItem.Type, List<ResourceLocation>>> index =
                new LinkedHashMap<>();
        List<CatalogItem> plugins = new ArrayList<>();
        for (CatalogItem item : this.items) {
            if (item.armor() != null) {
                ResourceLocation suit = item.armor().suitId();
                index.computeIfAbsent(suit, key -> new EnumMap<>(ArmorItem.Type.class))
                        .computeIfAbsent(item.armor().slot(), key -> new ArrayList<>())
                        .add(item.id());
            }
            if (item.plugin() != null) {
                plugins.add(item);
            }
        }
        index.replaceAll((suit, slots) -> {
            EnumMap<ArmorItem.Type, List<ResourceLocation>> copy =
                    new EnumMap<>(ArmorItem.Type.class);
            slots.forEach((slot, ids) -> copy.put(slot, List.copyOf(ids)));
            return copy;
        });
        this.armorBySuitSlot = Collections.unmodifiableMap(index);
        this.pluginItems = List.copyOf(plugins);
    }

    /**
     * Builds the client catalog from the current registry access. Resource/data sync invalidation
     * is explicit so a later call reconstructs all indices.
     */
    public static EquipmentCatalog get(@Nullable RegistryAccess registries) {
        if (registries == null) {
            return new EquipmentCatalog(new MinecraftEquipmentDefinitions(
                    net.minecraft.core.RegistryAccess.EMPTY), List.of());
        }
        synchronized (CACHE_LOCK) {
            if (cached != null && cachedAccess == registries && cachedGeneration == cacheGeneration) {
                return cached;
            }
            List<CatalogItem> items = new ArrayList<>();
            BuiltInRegistries.ITEM.holders().forEach(holder -> {
                ArmorDefinition armor = ArmorDataMaps.armor(holder);
                PluginDefinition plugin = ArmorDataMaps.plugin(holder);
                ResourceLocation id = holder.unwrapKey().map(ResourceKey::location).orElse(null);
                if (id != null && (armor != null || plugin != null)) {
                    items.add(new CatalogItem(id, armor, plugin));
                }
            });
            cached = new EquipmentCatalog(new MinecraftEquipmentDefinitions(registries), items,
                    registries);
            cachedAccess = registries;
            cachedGeneration = cacheGeneration;
            return cached;
        }
    }

    public static void invalidate() {
        synchronized (CACHE_LOCK) {
            cached = null;
            cachedAccess = null;
            cacheGeneration++;
        }
    }

    public EquipmentDefinitions definitions() {
        return definitions;
    }

    public List<CatalogItem> items() {
        return items;
    }

    public List<CatalogItem> pluginItems() {
        return pluginItems;
    }

    public List<ResourceLocation> armorItems(ResourceLocation suit, ArmorItem.Type slot) {
        EnumMap<ArmorItem.Type, List<ResourceLocation>> slots = armorBySuitSlot.get(suit);
        return slots == null ? List.of() : slots.getOrDefault(slot, List.of());
    }

    public List<ResourceLocation> abilitiesForSuit(ResourceLocation suit) {
        EnumMap<ArmorItem.Type, List<ResourceLocation>> slots = armorBySuitSlot.get(suit);
        if (slots == null) {
            return List.of();
        }
        LinkedHashSet<ResourceLocation> result = new LinkedHashSet<>();
        slots.values().forEach(result::addAll);
        return List.copyOf(result);
    }

    public ItemStack stack(ResourceLocation itemId) {
        CatalogItem item = byId.get(itemId);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        var value = BuiltInRegistries.ITEM.get(itemId);
        return value == Items.AIR && !itemId.equals(BuiltInRegistries.ITEM.getKey(Items.AIR))
                ? ItemStack.EMPTY : new ItemStack(value);
    }

    public Component itemName(ResourceLocation itemId) {
        ItemStack stack = stack(itemId);
        return stack.isEmpty() ? Component.literal(itemId.toString()) : stack.getHoverName();
    }

    public List<PluginCompatibilityRecord> pluginCompatibility() {
        if (this.pluginCompatibility != null) {
            return this.pluginCompatibility;
        }
        Map<ResourceLocation, PluginCompatibilityRecord> records = new LinkedHashMap<>();
        int pairs = 0;
        for (CatalogItem armorItem : this.items) {
            ArmorDefinition armor = armorItem.armor();
            if (armor == null || armor.pluginSlots().isEmpty()) {
                continue;
            }
            for (String slot : armor.pluginSlots()) {
                for (CatalogItem pluginItem : this.pluginItems) {
                    pairs++;
                    PluginValidation validation = PluginValidator.validate(armor, slot,
                            pluginItem.plugin(), pluginItem.id(), definitions);
                    if (!validation.ok()) {
                        continue;
                    }
                    ResourceLocation id = stableId(PLUGIN_COMPATIBILITY,
                            armorItem.id().toString(), slot, pluginItem.id().toString());
                    PluginCompatibilityRecord record = new PluginCompatibilityRecord(id,
                            armorItem.id(), slot, pluginItem.id(), pluginItem.plugin(), validation);
                    putUnique(records, id, record, "plugin compatibility");
                }
            }
        }
        this.pluginPairCount = pairs;
        List<PluginCompatibilityRecord> result = records.values().stream()
                .sorted(Comparator.comparing(record -> record.id().toString()))
                .toList();
        this.pluginCompatibility = result;
        return result;
    }

    public int pluginPairCount() {
        pluginCompatibility();
        return this.pluginPairCount;
    }

    public List<SuitRuleRecord> suitRules() {
        if (this.suitRules != null) {
            return this.suitRules;
        }
        Map<ResourceLocation, SuitRuleRecord> records = new LinkedHashMap<>();
        for (EquipmentDefinitions.SuitRule rule : definitions.suitRules()) {
            if (rule == null || rule.definition() == null || rule.id() == null) {
                continue;
            }
            SuitDefinition definition = rule.definition();
            EnumMap<ArmorItem.Type, List<ResourceLocation>> candidates =
                    new EnumMap<>(ArmorItem.Type.class);
            boolean missing = false;
            for (ArmorItem.Type slot : definition.requiredParts()) {
                LinkedHashSet<ResourceLocation> slotItems = new LinkedHashSet<>();
                for (ResourceLocation appearance : definition.acceptedFor(rule.id(), slot)) {
                    slotItems.addAll(armorItems(appearance, slot));
                }
                if (slotItems.isEmpty()) {
                    problems.add("Suit viewer page " + rule.id() + " has no item for required slot "
                            + slot.getName());
                    missing = true;
                    break;
                }
                candidates.put(slot, List.copyOf(slotItems));
            }
            if (missing) {
                continue;
            }
            List<RawArmor> representative = new ArrayList<>(definition.requiredParts().size());
            for (ArmorItem.Type slot : definition.requiredParts()) {
                representative.add(new RawArmor(slot, candidates.get(slot).get(0), List.of()));
            }
            EquipmentSnapshot snapshot = EquipmentResolver.resolve(representative, definitions);
            EquipmentSnapshot.SuitStatus status = snapshot.suit(rule.id()).orElse(null);
            if (status == null) {
                problems.add("Suit viewer page " + rule.id() + " could not resolve a representative");
                continue;
            }
            Optional<ResourceLocation> winningSuit = status.contributes()
                    ? Optional.of(rule.id())
                    : definition.exclusiveGroup().isEmpty() ? Optional.empty()
                    : snapshot.winningSuit(definition.exclusiveGroup())
                            .map(EquipmentSnapshot.SuitStatus::suitId);
            LinkedHashSet<ResourceLocation> query = new LinkedHashSet<>();
            candidates.values().forEach(query::addAll);
            ResourceLocation id = stableId(SUIT_RULES, rule.id().toString());
            SuitRuleRecord record = new SuitRuleRecord(id, rule.id(), definition,
                    Collections.unmodifiableMap(candidates), List.copyOf(query), winningSuit,
                    status.complete(), status.winner());
            putUnique(records, id, record, "suit rule");
        }
        List<SuitRuleRecord> result = records.values().stream()
                .sorted(Comparator.comparing(record -> record.id().toString()))
                .toList();
        this.suitRules = result;
        return result;
    }

    public List<AbilityRecord> abilities() {
        if (this.abilities != null) {
            return this.abilities;
        }
        Map<String, AbilityBuilder> groups = new LinkedHashMap<>();
        for (CatalogItem armorItem : this.items) {
            if (armorItem.armor() != null) {
                for (EffectSpec spec : armorItem.armor().effects()) {
                    addAbility(groups, AbilityKind.INNATE, spec, armorItem.id(),
                            List.of(armorItem.id()));
                }
            }
        }
        for (CatalogItem pluginItem : this.pluginItems) {
            PluginDefinition plugin = pluginItem.plugin();
            if (plugin != null) {
                addAbility(groups, AbilityKind.PLUGIN, plugin.effect(), pluginItem.id(),
                        List.of(pluginItem.id()));
            }
        }
        for (SuitRuleRecord rule : suitRules()) {
            for (EffectSpec spec : rule.definition().effects()) {
                addAbility(groups, AbilityKind.SUIT, spec, rule.ruleId(), rule.queryItems());
            }
        }
        EffectDescriptions.Context context = new EffectDescriptions.Context(this.registries);
        List<AbilityRecord> result = new ArrayList<>(groups.size());
        for (Map.Entry<String, AbilityBuilder> entry : groups.entrySet()) {
            AbilityBuilder builder = entry.getValue();
            Map.Entry<String, EffectSpec> representative = builder.specs.firstEntry();
            String pageName = builder.kind + " " + representative.getValue().type()
                    + "/" + representative.getValue().key();
            var resolved = EffectTypes.resolve(representative.getValue());
            if (resolved.error().isPresent()) {
                problems.add("Ability viewer page " + pageName + ": "
                        + resolved.error().get().message());
                continue;
            }
            ResolvedEffect effect = resolved.result().orElseThrow();
            if (EffectDescriptions.describe(effect, context) == null) {
                // Optional damage types, effects or attributes are missing on this client. Do not
                // publish a page whose only ability line would be hidden during rendering.
                problems.add("Ability viewer page " + pageName
                        + " is unavailable because optional content is missing");
                continue;
            }
            List<ResourceLocation> query = builder.query.stream().sorted().toList();
            List<ResourceLocation> sources = builder.sources.stream().sorted().toList();
            ResourceLocation id = stableId(ABILITY_SOURCES, builder.kind.name(), builder.identity);
            result.add(new AbilityRecord(id, builder.kind, representative.getValue(), effect,
                    query, sources, builder.specs.size() > 1));
        }
        result.sort(Comparator.comparing(record -> record.id().toString()));
        this.abilities = List.copyOf(result);
        return this.abilities;
    }

    public List<String> problems() {
        pluginCompatibility();
        suitRules();
        abilities();
        return List.copyOf(problems);
    }

    /**
     * Stable, collision-free synthetic ID: every component is hex encoded and separated by '/'.
     * The leading slash matches EMI's synthetic recipe convention and prevents the viewer from
     * looking the record up in the datapack recipe manager.
     */
    public static ResourceLocation stableId(String category, String... parts) {
        StringBuilder path = new StringBuilder("/").append(category);
        for (String part : parts) {
            path.append('/').append(HEX.formatHex(part.getBytes(StandardCharsets.UTF_8)));
        }
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path.toString());
    }

    private static void addAbility(Map<String, AbilityBuilder> groups, AbilityKind kind,
            EffectSpec spec, ResourceLocation source, List<ResourceLocation> queryItems) {
        String identity = identity(spec);
        String key = kind.name() + '\u0000' + identity;
        AbilityBuilder builder = groups.computeIfAbsent(key,
                ignored -> new AbilityBuilder(kind, identity));
        builder.specs.putIfAbsent(signature(spec), spec);
        builder.query.addAll(queryItems);
        builder.sources.add(source);
    }

    /** Full value signature, used only to choose a deterministic representative and detect variants. */
    private static String signature(EffectSpec spec) {
        StringBuilder result = new StringBuilder();
        result.append(spec.type()).append('\u0000').append(spec.key());
        for (Map.Entry<String, String> entry : new TreeMap<>(spec.params()).entrySet()) {
            result.append('\u0000').append(entry.getKey()).append('=').append(entry.getValue());
        }
        return result.toString();
    }

    /**
     * Stable semantic identity. Balance values (ratios, radii, cooldowns, amounts, multipliers)
     * are deliberately excluded so a balance edit updates the existing page instead of creating a
     * new recipe id and orphaning the old one. Selectors that change what an effect targets, and
     * behaviour switches, remain part of the identity.
     */
    private static String identity(EffectSpec spec) {
        StringBuilder result = new StringBuilder(spec.type().toString())
                .append('\u0000').append(spec.key());
        Map<String, String> params = spec.params();
        appendIdentity(result, "attribute", params.get("attribute"));
        if (params.containsKey("attribute")) {
            appendIdentity(result, "operation",
                    params.getOrDefault("operation", "add_value").toLowerCase(Locale.ROOT));
        }
        appendIdentity(result, "damage_type", params.get("damage_type"));
        String tag = params.get("damage_type_tag");
        appendIdentity(result, "damage_type_tag",
                tag == null ? null : tag.startsWith("#") ? tag.substring(1) : tag);
        String category = params.get("category");
        appendIdentity(result, "category",
                category == null ? null : category.toUpperCase(Locale.ROOT));
        String effects = params.get("effects");
        appendIdentity(result, "effects",
                effects == null || effects.isBlank() ? null : canonicalList(effects));
        if (EffectTypes.STEP_SILENCE.equals(spec.type())) {
            appendIdentity(result, "sneak_only",
                    params.getOrDefault("sneak_only", "false").toLowerCase(Locale.ROOT));
        }
        if (EffectTypes.EXPOSURE.equals(spec.type())) {
            appendIdentity(result, "on_attack",
                    params.getOrDefault("on_attack", "false").toLowerCase(Locale.ROOT));
            appendIdentity(result, "on_hurt",
                    params.getOrDefault("on_hurt", "true").toLowerCase(Locale.ROOT));
        }
        return result.toString();
    }

    private static void appendIdentity(StringBuilder result, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            result.append('\u0000').append(key).append('=').append(value);
        }
    }

    private static String canonicalList(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    private <T> void putUnique(Map<ResourceLocation, T> map, ResourceLocation id, T value,
            String description) {
        if (map.putIfAbsent(id, value) != null) {
            problems.add("Duplicate viewer id for " + description + ": " + id);
        }
    }

    public record CatalogItem(ResourceLocation id, @Nullable ArmorDefinition armor,
            @Nullable PluginDefinition plugin) {
    }

    public record PluginCompatibilityRecord(ResourceLocation id, ResourceLocation armorItem,
            String pluginSlot, ResourceLocation pluginItem, PluginDefinition plugin,
            PluginValidation validation) {
    }

    public record SuitRuleRecord(ResourceLocation id, ResourceLocation ruleId,
            SuitDefinition definition, Map<ArmorItem.Type, List<ResourceLocation>> candidates,
            List<ResourceLocation> queryItems, Optional<ResourceLocation> winningSuit,
            boolean complete, boolean winner) {
        public List<ResourceLocation> candidates(ArmorItem.Type slot) {
            return candidates.getOrDefault(slot, List.of());
        }
    }

    public record AbilityRecord(ResourceLocation id, AbilityKind kind, EffectSpec spec,
            ResolvedEffect effect, List<ResourceLocation> queryItems,
            List<ResourceLocation> sourceIds, boolean varies) {
    }

    public enum AbilityKind {
        INNATE,
        PLUGIN,
        SUIT
    }

    private static final class AbilityBuilder {
        private final AbilityKind kind;
        private final String identity;
        private final TreeMap<String, EffectSpec> specs = new TreeMap<>();
        private final LinkedHashSet<ResourceLocation> query = new LinkedHashSet<>();
        private final LinkedHashSet<ResourceLocation> sources = new LinkedHashSet<>();

        private AbilityBuilder(AbilityKind kind, String identity) {
            this.kind = kind;
            this.identity = identity;
        }
    }
}
