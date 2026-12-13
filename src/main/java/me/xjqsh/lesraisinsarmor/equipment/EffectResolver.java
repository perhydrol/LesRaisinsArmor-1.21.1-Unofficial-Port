package me.xjqsh.lesraisinsarmor.equipment;

import com.mojang.serialization.DataResult;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Expands innate, suit and installed-plugin definitions into one contribution list. Each source
 * keeps its own stable key, so identical effect types and parameters from different sources remain
 * separate. Invalid definitions produce a problem entry and are skipped.
 */
public final class EffectResolver {
    private EffectResolver() {
    }

    public record Options(boolean attributeEffects, boolean suitEffects) {
        public static Options current() {
            return new Options(CommonConfig.enableArmorAttribute.get(), CommonConfig.enableArmorSetEffect.get());
        }
    }

    public record Resolution(List<EffectContribution> contributions, List<String> problems) {
        public Resolution {
            contributions = List.copyOf(contributions);
            problems = List.copyOf(problems);
        }
    }

    public static Resolution resolve(EquipmentSnapshot snapshot, Options options) {
        Map<String, EffectContribution> byKey = new LinkedHashMap<>();
        List<String> problems = new ArrayList<>();

        for (EquipmentSnapshot.ArmorPiece piece : snapshot.pieces()) {
            ArmorDefinition armor = piece.definition();
            for (EffectSpec spec : armor.effects()) {
                if (!enabled(EffectSource.SourceKind.INNATE, spec, options)) {
                    continue;
                }
                add(byKey, problems, new EffectSource.Innate(piece.slot(), piece.itemId(), spec.key()), spec);
            }
            for (EquipmentSnapshot.PluginView plugin : piece.plugins()) {
                PluginDefinition definition = plugin.definition();
                if (definition == null || !plugin.active()) {
                    continue;
                }
                EffectSpec spec = definition.effect();
                if (!enabled(EffectSource.SourceKind.PLUGIN, spec, options)) {
                    continue;
                }
                add(byKey, problems,
                        new EffectSource.Plugin(piece.slot(), plugin.slot(), piece.itemId(), plugin.itemId(),
                                spec.key()),
                        spec);
            }
        }

        for (EquipmentSnapshot.SuitStatus suit : snapshot.suits()) {
            SuitDefinition definition = suit.definition();
            if (definition == null || !suit.contributes() || !options.suitEffects()) {
                continue;
            }
            for (EffectSpec spec : definition.effects()) {
                if (!enabled(EffectSource.SourceKind.SUIT, spec, options)) {
                    continue;
                }
                add(byKey, problems,
                        new EffectSource.Suit(suit.suitId(), definition.carrierSlot(), spec.key()), spec);
            }
        }

        List<EffectContribution> contributions = new ArrayList<>(byKey.values());
        contributions.sort(Comparator.comparing(EffectContribution::key));
        return new Resolution(contributions, problems);
    }

    private static boolean enabled(EffectSource.SourceKind source, EffectSpec spec, Options options) {
        boolean attribute = EffectTypes.ATTRIBUTE.equals(spec.type());
        if (attribute && !options.attributeEffects()) {
            return false;
        }
        return source != EffectSource.SourceKind.SUIT || options.suitEffects();
    }

    private static void add(Map<String, EffectContribution> byKey, List<String> problems, EffectSource source,
            EffectSpec spec) {
        String key = source.stableKey();
        if (byKey.containsKey(key)) {
            problems.add("Duplicate effect source " + key);
            return;
        }
        DataResult<ResolvedEffect> result = EffectTypes.resolve(spec);
        if (result.error().isPresent()) {
            problems.add(key + ": " + result.error().get().message());
            return;
        }
        byKey.put(key, new EffectContribution(source, spec, result.result().orElseThrow()));
    }
}
