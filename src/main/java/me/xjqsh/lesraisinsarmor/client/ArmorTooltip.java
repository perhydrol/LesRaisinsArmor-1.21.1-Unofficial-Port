package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.data.SuitId;
import me.xjqsh.lesraisinsarmor.effect.EffectSpec;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.LivingEquipmentReader;
import me.xjqsh.lesraisinsarmor.equipment.MinecraftEquipmentDefinitions;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Locale;

/**
 * Client-only tooltip body. It consumes the same synchronized definitions as the server resolver
 * and never reads server runtime state. Numbers come from effect parameters; language files only
 * provide the sentence templates.
 */
@OnlyIn(Dist.CLIENT)
public final class ArmorTooltip {
    private ArmorTooltip() {
    }

    public static void append(LrArmorItem item, ItemStack stack, List<Component> lines) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        if (definition == null) {
            return;
        }
        ResourceLocation suitId = definition.suitId();
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(
                LivingEquipmentReader.read(player),
                new MinecraftEquipmentDefinitions(player.level().registryAccess()));
        EquipmentSnapshot.SuitStatus displayStatus = snapshot.suits().stream()
                .filter(status -> status.definition() != null
                        && status.definition().accepts(status.suitId(), definition.slot(), suitId))
                .max(java.util.Comparator.comparingInt(status -> status.definition().priority()))
                .orElse(null);
        int count = displayStatus != null ? displayStatus.count() : snapshot.suitPartCount(suitId);
        int required = displayStatus != null ? displayStatus.requiredCount() : 4;
        lines.add(Component.translatable("tooltip.lramrmor.suit",
                        Component.translatable("suit.lrarmor." + suitId.getPath()),
                        Component.literal(String.format(Locale.ROOT, "(%d/%d)", count, required)))
                .withStyle(ChatFormatting.GRAY));

        if (!definition.effects().isEmpty()) {
            lines.add(Component.translatable("tooltip.lrarmor.innate").withStyle(ChatFormatting.DARK_GRAY));
            appendEffects(lines, definition.effects(), player);
        }

        for (EquipmentSnapshot.SuitStatus status : snapshot.suits()) {
            if (!status.contributes() || !status.definition().accepts(status.suitId(), definition.slot(), suitId)) {
                continue;
            }
            lines.add(Component.translatable("tooltip.lrarmor.active_suit",
                            Component.translatable("suit.lrarmor." + status.suitId().getPath()))
                    .withStyle(ChatFormatting.GOLD));
            appendEffects(lines, status.definition().effects(), player);
        }

        snapshot.suits().stream()
                .filter(status -> status.complete() && !status.winner()
                        && status.definition() != null && !status.definition().exclusiveGroup().isEmpty()
                        && status.definition().accepts(status.suitId(), definition.slot(), suitId))
                .findFirst()
                .flatMap(status -> snapshot.winningSuit(status.definition().exclusiveGroup()))
                .ifPresent(winner -> lines.add(Component.translatable("tooltip.lrarmor.upgraded_by",
                                Component.translatable("suit.lrarmor." + winner.suitId().getPath()))
                        .withStyle(ChatFormatting.DARK_GRAY)));

        boolean equipped = stack.equals(player.getItemBySlot(item.getEquipmentSlot()));
        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            MutableComponent part = Component.translatable("item.lrarmor." + suitId.getPath() + "_" + slot.getName());
            boolean sameSuit = snapshot.piece(slot)
                    .map(piece -> piece.suitId().equals(suitId))
                    .orElse(false);
            part.withStyle(equipped && sameSuit ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            lines.add(part);
        }
    }

    private static void appendEffects(List<Component> lines, List<EffectSpec> effects, Player player) {
        for (EffectSpec spec : effects) {
            EffectTypes.resolve(spec).result().ifPresent(effect -> {
                MutableComponent line = describe(effect, player);
                if (line != null) {
                    lines.add(line.withStyle(ChatFormatting.BLUE));
                }
            });
        }
    }

    private static MutableComponent describe(ResolvedEffect effect, Player player) {
        if (effect instanceof ResolvedEffect.Attribute attribute) {
            Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.getHolder(attribute.attribute()).orElse(null);
            if (holder == null) {
                return null;
            }
            String amount = attribute.operation() == AttributeModifier.Operation.ADD_VALUE
                    ? format(attribute.amount())
                    : Math.round(attribute.amount() * 100.0D) + "%";
            return Component.translatable("tooltip.lrarmor.attribute", amount,
                    Component.translatable(holder.value().getDescriptionId()));
        }
        if (effect instanceof ResolvedEffect.DamageReduction reduction) {
            if (!filterAvailable(reduction.filter(), player)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_reduction",
                    filterName(reduction.filter()), Math.round(reduction.ratio() * 100.0F));
        }
        if (effect instanceof ResolvedEffect.DamageVulnerability vulnerability) {
            if (!filterAvailable(vulnerability.filter(), player)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_vulnerability",
                    filterName(vulnerability.filter()), Math.round(vulnerability.ratio() * 100.0F));
        }
        if (effect instanceof ResolvedEffect.DamageImmunity immunity) {
            if (!filterAvailable(immunity.filter(), player)) {
                return null;
            }
            return Component.translatable("tooltip.lrarmor.damage_immunity", filterName(immunity.filter()));
        }
        if (effect instanceof ResolvedEffect.EffectImmunity immunity) {
            MutableComponent names = Component.empty();
            boolean first = true;
            for (ResourceLocation id : immunity.effects()) {
                Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.getHolder(id).orElse(null);
                if (holder == null) {
                    continue;
                }
                if (!first) {
                    names.append(", ");
                }
                names.append(Component.translatable(holder.value().getDescriptionId()));
                first = false;
            }
            return first ? null : Component.translatable("tooltip.lrarmor.effect_immunity", names);
        }
        if (effect instanceof ResolvedEffect.EffectDuration duration) {
            return Component.translatable("tooltip.lrarmor.effect_duration",
                    Math.round(duration.multiplier() * 100.0D) + "%");
        }
        if (effect instanceof ResolvedEffect.Rescue rescue) {
            return Component.translatable("tooltip.lrarmor.rescue",
                    Math.round(rescue.threshold() * 100.0F), rescue.regenerationAmplifier() + 1,
                    rescue.regenerationDuration(), rescue.cooldownTicks());
        }
        if (effect instanceof ResolvedEffect.StepSilence silence) {
            return Component.translatable(silence.mode() == ResolvedEffect.StepSilence.Mode.SNEAK_ONLY
                    ? "tooltip.lrarmor.step_silence_sneak" : "tooltip.lrarmor.step_silence_walk");
        }
        if (effect instanceof ResolvedEffect.Visibility visibility) {
            if (visibility.stillTicks() <= 0) {
                return Component.translatable("tooltip.lrarmor.visibility",
                        format(visibility.multiplier()));
            }
            return Component.translatable("tooltip.lrarmor.visibility_still", format(visibility.multiplier()),
                    visibility.stillTicks(), format(visibility.stillMultiplier()));
        }
        if (effect instanceof ResolvedEffect.Exposure exposure) {
            return Component.translatable("tooltip.lrarmor.exposure", exposure.ticks(),
                    Component.translatable(exposure.onAttack() && exposure.onHurt()
                            ? "tooltip.lrarmor.exposure_both"
                            : exposure.onAttack() ? "tooltip.lrarmor.exposure_attack"
                            : "tooltip.lrarmor.exposure_hurt"));
        }
        if (effect instanceof ResolvedEffect.Scan scan) {
            return Component.translatable("tooltip.lrarmor.scan", format(scan.radius()),
                    scan.durationTicks(), scan.cooldownTicks(), scan.durabilityCost());
        }
        if (effect instanceof ResolvedEffect.Exhaustion exhaustion) {
            return Component.translatable("tooltip.lrarmor.exhaustion",
                    format(exhaustion.generalMultiplier()), format(exhaustion.sprintMultiplier()));
        }
        return null;
    }

    private static boolean filterAvailable(ResolvedEffect.DamageFilter filter, Player player) {
        if (filter == null || filter.type() == null && filter.tag() == null && filter.category() == null) {
            return true;
        }
        if (filter.type() != null) {
            return player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .containsKey(filter.type());
        }
        if (filter.tag() != null) {
            return player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getTag(net.minecraft.tags.TagKey.create(Registries.DAMAGE_TYPE, filter.tag()))
                    .isPresent();
        }
        return switch (filter.category()) {
            case BULLET -> player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getTag(ModTags.BULLETS).isPresent();
            default -> true;
        };
    }

    private static Component filterName(ResolvedEffect.DamageFilter filter) {
        if (filter == null || filter.type() == null && filter.tag() == null && filter.category() == null) {
            return Component.translatable("tooltip.lrarmor.filter.all");
        }
        if (filter.type() != null) {
            return Component.literal(filter.type().toString());
        }
        if (filter.tag() != null) {
            return Component.literal("#" + filter.tag());
        }
        return Component.translatable("tooltip.lrarmor.filter." + filter.category().name().toLowerCase(Locale.ROOT));
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-9D) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
