package me.xjqsh.lesraisinsarmor.compat.viewer;

import me.xjqsh.lesraisinsarmor.client.EffectDescriptions;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.AbilityRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.PluginCompatibilityRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.SuitRuleRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared page text and input grouping for JEI and EMI. It only consumes definition records and the
 * synchronized registries, so a static index never depends on the current player's loadout.
 */
public final class ViewerText {
    private ViewerText() {
    }

    public static List<List<ResourceLocation>> inputGroups(PluginCompatibilityRecord record) {
        return List.of(List.of(record.armorItem()), List.of(record.pluginItem()));
    }

    public static List<List<ResourceLocation>> inputGroups(SuitRuleRecord record) {
        List<List<ResourceLocation>> groups = new ArrayList<>();
        for (ArmorItem.Type slot : record.definition().requiredParts()) {
            groups.add(record.candidates(slot));
        }
        return List.copyOf(groups);
    }

    public static List<List<ResourceLocation>> inputGroups(AbilityRecord record) {
        return List.of(record.queryItems());
    }

    public static List<Component> lines(PluginCompatibilityRecord record) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("viewer.lrarmor.plugin_compat.note")
                .withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("viewer.lrarmor.plugin_compat.armor",
                itemName(record.armorItem())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("viewer.lrarmor.plugin_compat.slot",
                Component.literal(record.pluginSlot())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("viewer.lrarmor.plugin_compat.plugin",
                itemName(record.pluginItem())).withStyle(ChatFormatting.GRAY));
        Component effect = EffectDescriptions.describe(record.plugin().effect(), context());
        if (effect != null) {
            lines.add(effect);
        }
        return lines;
    }

    public static List<Component> lines(SuitRuleRecord record) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("suit.lrarmor." + record.ruleId().getPath())
                .withStyle(ChatFormatting.GOLD));
        for (ArmorItem.Type slot : record.definition().requiredParts()) {
            List<ResourceLocation> candidates = record.candidates(slot);
            MutableComponent names = Component.empty();
            for (int i = 0; i < candidates.size(); i++) {
                if (i > 0) {
                    names.append(" / ");
                }
                names.append(itemName(candidates.get(i)));
            }
            lines.add(Component.translatable("viewer.lrarmor.suit.part",
                            Component.translatable("tooltip.lrarmor.slot." + slot.getName()), names)
                    .withStyle(ChatFormatting.GRAY));
        }
        boolean mixed = false;
        for (ArmorItem.Type slot : record.definition().requiredParts()) {
            for (ResourceLocation accepted : record.definition().acceptedFor(record.ruleId(), slot)) {
                if (!accepted.equals(record.ruleId())) {
                    mixed = true;
                    break;
                }
            }
            if (mixed) {
                break;
            }
        }
        if (mixed) {
            lines.add(Component.translatable("viewer.lrarmor.suit.mixed")
                    .withStyle(ChatFormatting.GRAY));
        }
        // A representative loadout only proves that the rule can be constructed. It cannot prove
        // which rule wins for every candidate combination, so never present it as current state.
        if (!record.definition().exclusiveGroup().isEmpty()) {
            lines.add(Component.translatable("viewer.lrarmor.suit.exclusive")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        EffectDescriptions.appendTo(lines, record.definition().effects(), context());
        return lines;
    }

    public static List<Component> lines(AbilityRecord record) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("viewer.lrarmor.ability." + record.kind().name().toLowerCase())
                .withStyle(ChatFormatting.GRAY));
        MutableComponent effect = EffectDescriptions.describe(record.effect(), context());
        if (effect != null) {
            lines.add(effect.withStyle(EffectDescriptions.style(record.effect())));
        }
        if (record.varies()) {
            lines.add(Component.translatable("viewer.lrarmor.ability.varies")
                    .withStyle(ChatFormatting.GRAY));
        }
        for (ResourceLocation source : record.sourceIds()) {
            Component sourceName = record.kind() == EquipmentCatalog.AbilityKind.SUIT
                    ? Component.translatable("suit.lrarmor." + source.getPath())
                    : itemName(source);
            lines.add(Component.translatable("viewer.lrarmor.ability.source", sourceName)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (record.kind() == EquipmentCatalog.AbilityKind.SUIT) {
            lines.add(Component.translatable("viewer.lrarmor.ability.suit_condition")
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static Component itemName(ResourceLocation id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        return stack.isEmpty() ? Component.literal(id.toString()) : stack.getHoverName();
    }

    private static EffectDescriptions.Context context() {
        return EffectDescriptions.Context.of(net.minecraft.client.Minecraft.getInstance().level);
    }
}
