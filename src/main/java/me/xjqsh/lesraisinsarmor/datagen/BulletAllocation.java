package me.xjqsh.lesraisinsarmor.datagen;

import net.minecraft.world.item.ArmorItem;

import java.util.Locale;
import java.util.Map;

/**
 * Splits a full-set bullet target across helmet, chestplate, leggings, boots and the remaining
 * suit reward. Each source gets {@code 1 - (1 - target)^weight}, so multiplying all five sources
 * reconstructs the original target instead of adding five independent percentages.
 *
 * <p>The joker armed pair deliberately has no full reward. The mixed joker rule keeps the normal
 * joker leg/boot values and back-solves its full reward from the remaining product.</p>
 */
public final class BulletAllocation {
    public static final double HELMET_WEIGHT = 0.15D;
    public static final double CHESTPLATE_WEIGHT = 0.30D;
    public static final double LEGGINGS_WEIGHT = 0.10D;
    public static final double BOOTS_WEIGHT = 0.05D;
    public static final double FULL_WEIGHT = 0.40D;

    private static final double CHEMICAL_MIXED_TARGET = 0.05D;
    private static final double JOKER_MIXED_TARGET = 0.15D;

    private static final Map<String, Double> TARGETS = Map.ofEntries(
            Map.entry("chemical_protective", 0.05D),
            Map.entry("armored_chemical", 0.18D),
            Map.entry("attacker", 0.20D),
            Map.entry("defender", 0.30D),
            Map.entry("scout", 0.10D),
            Map.entry("sniper", 0.12D),
            Map.entry("medical", 0.12D),
            Map.entry("atf", 0.08D),
            Map.entry("atf_vest", 0.25D),
            Map.entry("dea", 0.08D),
            Map.entry("dea_armed", 0.20D),
            Map.entry("fbi", 0.12D),
            Map.entry("fbi_armed", 0.35D),
            Map.entry("irs", 0.05D),
            Map.entry("joker", 0.03D),
            Map.entry("joker_armed", 0.15D));

    private BulletAllocation() {
    }

    public static double partRatio(String suitId, ArmorItem.Type type) {
        Double target = TARGETS.get(suitId);
        double weight = weight(type);
        return target == null || weight <= 0.0D ? 0.0D : combine(target, weight);
    }

    /**
     * Full-set reward for a suit rule. Item suits use the documented 40% weight; the two special
     * rules are handled explicitly because they do not have four same-suit parts.
     */
    public static double fullRatio(String ruleId) {
        return switch (ruleId) {
            case "chemical_mixed" -> combine(CHEMICAL_MIXED_TARGET, FULL_WEIGHT);
            case "joker_mixed" -> jokerMixedFullRatio();
            case "joker_armed_pair" -> 0.0D;
            default -> {
                Double target = TARGETS.get(ruleId);
                yield target == null ? 0.0D : combine(target, FULL_WEIGHT);
            }
        };
    }

    public static String format(double ratio) {
        return String.format(Locale.ROOT, "%.6f", ratio);
    }

    private static double jokerMixedFullRatio() {
        double remaining = 1.0D - JOKER_MIXED_TARGET;
        remaining /= 1.0D - partRatio("joker_armed", ArmorItem.Type.HELMET);
        remaining /= 1.0D - partRatio("joker_armed", ArmorItem.Type.CHESTPLATE);
        remaining /= 1.0D - partRatio("joker", ArmorItem.Type.LEGGINGS);
        remaining /= 1.0D - partRatio("joker", ArmorItem.Type.BOOTS);
        return Math.max(0.0D, Math.min(1.0D, 1.0D - remaining));
    }

    private static double weight(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> HELMET_WEIGHT;
            case CHESTPLATE -> CHESTPLATE_WEIGHT;
            case LEGGINGS -> LEGGINGS_WEIGHT;
            case BOOTS -> BOOTS_WEIGHT;
            default -> 0.0D;
        };
    }

    private static double combine(double target, double weight) {
        return 1.0D - Math.pow(1.0D - target, weight);
    }
}
