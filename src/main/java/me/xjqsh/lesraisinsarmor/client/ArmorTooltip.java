package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Client-only tooltip body. Static definition lines never touch the player's equipment and are safe
 * during JEI/EMI index construction. Dynamic progress is appended only for a real container-screen
 * tooltip, from the shared read-only loadout view.
 */
@OnlyIn(Dist.CLIENT)
public final class ArmorTooltip {
    private ArmorTooltip() {
    }

    /** Called from {@code LrArmorItem.appendHoverText}; contains no player loadout context. */
    public static void append(LrArmorItem item, ItemStack stack, List<Component> lines) {
        lines.addAll(staticLines(stack));
    }

    public static List<Component> staticLines(ItemStack stack) {
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        if (definition == null) {
            return List.of();
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.TOOLTIP_STATIC);
        try {
            EquipmentCatalog catalog = catalog();
            List<Component> lines = new ArrayList<>();
            appendDefinition(lines, definition);
            appendParts(lines, definition, catalog);
            RenderProfiler.recordTooltipStatic();
            return List.copyOf(lines);
        } finally {
            RenderProfiler.end(ProfileSession.Probe.TOOLTIP_STATIC, start);
        }
    }

    /**
     * Appends current progress only when the local player is actually hovering a container item.
     * The cached view is consumed as-is; this method never resolves equipment.
     */
    public static void appendDynamic(ItemStack stack, List<Component> lines) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        if (player == null || definition == null || !ClientEquipmentView.isFor(player)) {
            return;
        }
        EquipmentSnapshot snapshot = ClientEquipmentView.snapshot();
        ResourceLocation suitId = definition.suitId();
        List<EquipmentSnapshot.SuitStatus> statuses = snapshot.suits().stream()
                .filter(status -> status.definition() != null
                        && status.definition().accepts(status.suitId(), definition.slot(), suitId)
                        && (status.count() > 0 || status.complete()))
                .sorted(java.util.Comparator
                        .comparing((EquipmentSnapshot.SuitStatus status) -> !status.contributes())
                        .thenComparing(status -> !status.complete())
                        .thenComparing(java.util.Comparator.comparingInt(
                                (EquipmentSnapshot.SuitStatus status) ->
                                        status.definition().priority()).reversed())
                        .thenComparing(status -> status.suitId().toString()))
                .limit(4)
                .toList();
        if (statuses.isEmpty()) {
            EquipmentCatalog catalog = catalog();
            int required = Math.max(1, candidateSlotCount(catalog, suitId));
            int count = snapshot.suitPartCount(suitId);
            lines.add(progressLine(suitId, count, required, null, snapshot));
            return;
        }
        for (EquipmentSnapshot.SuitStatus status : statuses) {
            lines.add(progressLine(status.suitId(), status.count(), status.requiredCount(),
                    status, snapshot));
            if (status.contributes()) {
                EffectDescriptions.appendTo(lines, status.definition().effects(),
                        EffectDescriptions.Context.of(minecraft.level));
            }
        }
    }

    private static Component progressLine(ResourceLocation suitId, int count, int required,
            EquipmentSnapshot.SuitStatus status, EquipmentSnapshot snapshot) {
        MutableComponent line = Component.translatable("tooltip.lrarmor.suit",
                Component.translatable("suit.lrarmor." + suitId.getPath()),
                Component.literal(String.format(Locale.ROOT, "(%d/%d)", count, required)));
        if (status != null && status.contributes()) {
            line.append(" ").append(Component.translatable("tooltip.lrarmor.suit_state.active")
                    .withStyle(ChatFormatting.GOLD));
        } else if (status != null && status.complete() && !status.winner()
                && status.definition() != null && !status.definition().exclusiveGroup().isEmpty()) {
            var winner = snapshot.winningSuit(status.definition().exclusiveGroup());
            if (winner.isPresent()) {
                line.append(" ").append(Component.translatable("tooltip.lrarmor.suit_state.replaced",
                                Component.translatable("suit.lrarmor."
                                        + winner.get().suitId().getPath()))
                        .withStyle(ChatFormatting.DARK_GRAY));
            } else {
                line.append(" ").append(Component.translatable(
                                "tooltip.lrarmor.suit_state.replaced_unknown")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return line.withStyle(ChatFormatting.GRAY);
    }

    private static void appendDefinition(List<Component> lines, ArmorDefinition definition) {
        ResourceLocation suitId = definition.suitId();
        lines.add(Component.translatable("tooltip.lrarmor.suit_name",
                        Component.translatable("suit.lrarmor." + suitId.getPath()))
                .withStyle(ChatFormatting.GRAY));
        if (!definition.effects().isEmpty()) {
            lines.add(Component.translatable("tooltip.lrarmor.innate").withStyle(ChatFormatting.DARK_GRAY));
            EffectDescriptions.appendTo(lines, definition.effects(),
                    EffectDescriptions.Context.of(Minecraft.getInstance().level));
        }
    }

    private static void appendParts(List<Component> lines, ArmorDefinition definition,
            EquipmentCatalog catalog) {
        ResourceLocation suitId = definition.suitId();
        List<ResourceLocation> candidates = catalog.abilitiesForSuit(suitId);
        if (candidates.isEmpty()) {
            return;
        }
        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            List<ResourceLocation> items = catalog.armorItems(suitId, slot);
            if (items.isEmpty()) {
                continue;
            }
            MutableComponent names = Component.empty();
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    names.append(" / ");
                }
                names.append(catalog.itemName(items.get(i)));
            }
            lines.add(Component.translatable("tooltip.lrarmor.part",
                            Component.translatable("tooltip.lrarmor.slot." + slot.getName()), names)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static int candidateSlotCount(EquipmentCatalog catalog, ResourceLocation suitId) {
        int count = 0;
        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            if (!catalog.armorItems(suitId, slot).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private static EquipmentCatalog catalog() {
        Minecraft minecraft = Minecraft.getInstance();
        return EquipmentCatalog.get(minecraft.level == null ? null : minecraft.level.registryAccess());
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (event.getItemStack().isEmpty()) {
                return;
            }
            PluginDefinition plugin = ArmorDataMaps.plugin(event.getItemStack());
            if (plugin != null) {
                appendPluginStatic(plugin, event.getToolTip());
                return;
            }
            if (event.getEntity() != minecraft.player
                    || !(minecraft.screen instanceof AbstractContainerScreen<?> screen)
                    || ArmorDataMaps.armor(event.getItemStack()) == null
                    || !isHovered(screen, event.getItemStack())) {
                return;
            }
            appendDynamic(event.getItemStack(), event.getToolTip());
        }

        /**
         * Proves that this tooltip request is for the slot or carried stack actually under the
         * mouse. Search indexes and recipe viewers can build tooltips while a container screen is
         * open; those requests must never see live loadout progress.
         */
        private static boolean isHovered(AbstractContainerScreen<?> screen, ItemStack stack) {
            Slot slot = screen.getSlotUnderMouse();
            if (slot != null && slot.hasItem()
                    && ItemStack.isSameItemSameComponents(slot.getItem(), stack)) {
                return true;
            }
            ItemStack carried = screen.getMenu().getCarried();
            return !carried.isEmpty() && ItemStack.isSameItemSameComponents(carried, stack);
        }
    }

    /** Ordinary-item plugins have no LrArmorItem override, so their effect is added here. */
    public static void appendPluginStatic(PluginDefinition plugin, List<Component> lines) {
        lines.add(Component.translatable("tooltip.lrarmor.plugin_effect").withStyle(ChatFormatting.DARK_GRAY));
        EffectDescriptions.appendTo(lines, List.of(plugin.effect()),
                EffectDescriptions.Context.of(Minecraft.getInstance().level));
    }
}
