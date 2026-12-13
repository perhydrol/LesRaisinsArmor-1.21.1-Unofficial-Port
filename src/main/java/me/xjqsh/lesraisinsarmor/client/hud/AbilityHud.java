package me.xjqsh.lesraisinsarmor.client.hud;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.client.scan.ScanClientState;
import me.xjqsh.lesraisinsarmor.client.scan.ScanKeyHandler;
import me.xjqsh.lesraisinsarmor.client.scan.ScanRequestTracker;
import me.xjqsh.lesraisinsarmor.config.ClientConfig;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.OptionalLong;

/**
 * Single registered GUI layer for active abilities. The layer only consumes the published
 * {@link ClientEquipmentView}, request tracker and scan result metadata. It never resolves
 * equipment, sends packets or writes cooldowns while rendering.
 *
 * <p>Layout is cached by screen size, anchor, offsets, scale, key label and result-line presence.
 * Status text is rebuilt only when the state or the integer-second count changes.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class AbilityHud {
    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "ability_hud");
    private static final int PANEL = 20;
    private static final int ICON_OFFSET = 2;
    private static final int TEXT_X = 23;
    private static final int TEXT_WIDTH = 78;
    private static final int EMPTY_MESSAGE_TICKS = 40;
    private static final int SYNC_GRACE_TICKS = 20;

    private static final int COLOR_BACKGROUND = 0xB0101418;
    private static final int COLOR_TEXT = 0xFFF2F2F2;
    private static final int COLOR_MUTED = 0xFFA0A8B0;
    private static final int COLOR_READY = 0xFF55E0C0;
    private static final int COLOR_COOLDOWN = 0xFF4A90E2;
    private static final int COLOR_WAIT = 0xFFE0C040;
    private static final int COLOR_DURABILITY = 0xFFE0A040;
    private static final int COLOR_ERROR = 0xFFE06060;
    private static final int COLOR_DISABLED = 0xFF808890;

    private static Entry entry;
    private static Component keyLabel = Component.empty();
    private static String keyLabelString = "";
    private static int keyLabelWidth;

    private static Component statusText = Component.empty();
    private static Component resultText;
    private static String cooldownLabelText = "";
    private static int lastLabelSeconds = -1;
    private static Status lastStatus;
    private static ScanFeedbackPayload.Reason lastReason;
    private static int lastCooldownSeconds = -1;
    private static int lastResultSession = -1;
    private static int lastResultSeconds = -1;
    private static ResultMode lastResultMode;

    private static boolean layoutValid;
    private static int layoutScreenWidth;
    private static int layoutScreenHeight;
    private static double layoutScale;
    private static ClientConfig.HudAnchor layoutAnchor;
    private static int layoutOffsetX;
    private static int layoutOffsetY;
    private static int layoutKeyWidth;
    private static boolean layoutShowResult;
    private static Layout layout;

    private AbilityHud() {
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || player.isDeadOrDying()) {
            entry = null;
            return;
        }
        updateKeyLabel(minecraft);
        ScanAbility ability = ClientEquipmentView.scanAbility();
        if (ability == null) {
            ScanRequestTracker.clearTransient(minecraft.level.getGameTime());
            entry = null;
            layoutValid = false;
            return;
        }
        String sourceKey = ability.stableKey();
        ScanRequestTracker.equipmentChanged(minecraft.level.getGameTime(), sourceKey);
        if (entry != null && !entry.sourceKey.equals(sourceKey)) {
            layoutValid = false;
        }

        long now = minecraft.level.getGameTime();
        OptionalLong cooldownEnd = ClientEquipmentView.cooldownEnd(player, ability);
        long remaining = cooldownEnd.isPresent() ? Math.max(0L, cooldownEnd.getAsLong() - now) : 0L;
        int total = Math.max(0, ability.effect().cooldownTicks());
        boolean cooldown = remaining > 0L;
        boolean carrierMissing = cooldownEnd.isEmpty();
        ItemStack sourceStack = ClientEquipmentView.sourceStack(player, ability.source());
        boolean durable = !sourceStack.isEmpty()
                && ScanAbility.hasDurability(player, sourceStack, ability.effect().durabilityCost());
        boolean pending = ScanRequestTracker.hasPending();
        boolean started = ScanRequestTracker.isStarted();
        ScanRequestTracker.Feedback feedback = ScanRequestTracker.feedback();
        ScanClientState.Result result = ScanClientState.current();
        if (result != null && (!result.dimension().equals(minecraft.level.dimension().location())
                || !result.visibleAt(now))) {
            result = null;
        }
        boolean serverEnabled = ClientEquipmentView.serverScanEnabled();

        Status status;
        ScanFeedbackPayload.Reason reason = feedback == null ? null : feedback.reason();
        if (!serverEnabled) {
            status = Status.DISABLED;
        } else if (pending) {
            status = started ? Status.PROCESSING : Status.REQUESTING;
        } else if (feedback != null) {
            status = Status.FEEDBACK;
        } else if (cooldown) {
            status = Status.COOLDOWN;
        } else if (sourceStack.isEmpty() || carrierMissing) {
            status = Status.SYNCING;
        } else if (!durable) {
            status = Status.DURABILITY;
        } else if (needsCooldownSync(result, now, total)) {
            status = Status.SYNCING;
        } else {
            status = Status.READY;
        }

        int cooldownSeconds = cooldown ? (int) Math.ceil(remaining / 20.0D) : 0;
        updateStatusText(status, reason, cooldownSeconds);

        ResultMode resultMode = resultMode(result, now);
        int resultSeconds = resultMode == ResultMode.TIME ? result.remainingSeconds(now) : 0;
        updateResultText(result, resultMode, resultSeconds);
        boolean showResult = resultMode != ResultMode.NONE && resultText != null;

        boolean active = status != Status.READY || showResult;
        if (ClientConfig.hudOnlyWhenActive != null && ClientConfig.hudOnlyWhenActive.get() && !active) {
            entry = null;
            return;
        }

        ItemStack icon = entry != null && entry.sourceKey.equals(sourceKey)
                ? entry.icon : iconFor(player, ability);
        float ratio = total > 0 ? Math.min(1.0F, remaining / (float) total) : 0.0F;
        if (!cooldown || cooldownSeconds <= 0) {
            cooldownLabelText = "";
            lastLabelSeconds = -1;
        } else if (cooldownSeconds != lastLabelSeconds) {
            lastLabelSeconds = cooldownSeconds;
            cooldownLabelText = cooldownSeconds > 999 ? "999+" : Integer.toString(cooldownSeconds);
        }
        entry = new Entry(sourceKey, icon, status, statusText, resultText,
                ratio, accent(status), cooldownLabelText, showResult);
        if (layoutValid && layoutShowResult != showResult) {
            layoutValid = false;
        }
    }

    private static boolean needsCooldownSync(ScanClientState.Result result, long now, int total) {
        // An empty scan is charged exactly like a non-empty one. Waiting only for non-empty results
        // briefly shows "ready" after the result packet but before the item component arrives.
        return total > 0 && result != null
                && now - result.startTick() <= SYNC_GRACE_TICKS;
    }

    private static ResultMode resultMode(ScanClientState.Result result, long now) {
        if (result == null || !result.visibleAt(now)) {
            return ResultMode.NONE;
        }
        if (result.serverEmpty()) {
            return now - result.startTick() <= EMPTY_MESSAGE_TICKS ? ResultMode.EMPTY : ResultMode.NONE;
        }
        if (result.positions().isEmpty()) {
            return ResultMode.NOT_LOADED;
        }
        return ResultMode.TIME;
    }

    private static void updateStatusText(Status status, ScanFeedbackPayload.Reason reason,
            int cooldownSeconds) {
        if (status == lastStatus && reason == lastReason
                && (status != Status.COOLDOWN || cooldownSeconds == lastCooldownSeconds)) {
            return;
        }
        lastStatus = status;
        lastReason = reason;
        lastCooldownSeconds = cooldownSeconds;
        statusText = switch (status) {
            case READY -> Component.translatable("hud.lrarmor.ready");
            case COOLDOWN -> Component.translatable("hud.lrarmor.cooldown", cooldownSeconds);
            case REQUESTING -> Component.translatable("hud.lrarmor.requesting");
            case PROCESSING -> Component.translatable("hud.lrarmor.scanning");
            case DURABILITY -> Component.translatable("hud.lrarmor.durability");
            case SYNCING -> Component.translatable("hud.lrarmor.syncing");
            case DISABLED -> Component.translatable("hud.lrarmor.disabled");
            case FEEDBACK -> reason == null ? Component.empty()
                    : Component.translatable(reason.translationKey());
        };
        RenderProfiler.recordHudText();
    }

    private static void updateResultText(ScanClientState.Result result, ResultMode mode,
            int resultSeconds) {
        int session = result == null ? -1 : result.session();
        if (session == lastResultSession && mode == lastResultMode
                && (mode != ResultMode.TIME || resultSeconds == lastResultSeconds)) {
            return;
        }
        lastResultSession = session;
        lastResultMode = mode;
        lastResultSeconds = resultSeconds;
        resultText = switch (mode) {
            case EMPTY -> Component.translatable("hud.lrarmor.empty");
            case NOT_LOADED -> Component.translatable("hud.lrarmor.not_loaded");
            case TIME -> result == null ? null
                    : Component.translatable("hud.lrarmor.result_time", resultSeconds);
            case NONE -> null;
        };
        RenderProfiler.recordHudText();
    }

    private static void updateKeyLabel(Minecraft minecraft) {
        String text = ScanKeyHandler.SCAN_KEY.isUnbound()
                ? Component.translatable("hud.lrarmor.unbound").getString()
                : ScanKeyHandler.SCAN_KEY.getTranslatedKeyMessage().getString();
        if (text.equals(keyLabelString)) {
            return;
        }
        keyLabelString = text;
        keyLabel = ScanKeyHandler.SCAN_KEY.isUnbound()
                ? Component.literal(text).withStyle(ChatFormatting.RED)
                : Component.literal(text).withStyle(ChatFormatting.GRAY);
        keyLabelWidth = minecraft.font.width(text);
        layoutValid = false;
    }

    private static ItemStack iconFor(LocalPlayer player, ScanAbility ability) {
        ResourceLocation id = switch (ability.source()) {
            case me.xjqsh.lesraisinsarmor.effect.EffectSource.Innate innate -> innate.armorItem();
            case me.xjqsh.lesraisinsarmor.effect.EffectSource.Plugin plugin -> plugin.pluginItem();
            case me.xjqsh.lesraisinsarmor.effect.EffectSource.Suit suit -> player.getItemBySlot(
                    suit.armorSlot().getSlot()).isEmpty()
                            ? null
                            : BuiltInRegistries.ITEM.getKey(
                                    player.getItemBySlot(suit.armorSlot().getSlot()).getItem());
        };
        if (id == null) {
            return new ItemStack(Items.SPYGLASS);
        }
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        return stack.isEmpty() ? new ItemStack(Items.SPYGLASS) : stack;
    }

    private static int accent(Status status) {
        return switch (status) {
            case READY -> COLOR_READY;
            case COOLDOWN -> COLOR_COOLDOWN;
            case REQUESTING, PROCESSING -> COLOR_WAIT;
            case DURABILITY -> COLOR_DURABILITY;
            case FEEDBACK -> COLOR_ERROR;
            case DISABLED, SYNCING -> COLOR_DISABLED;
        };
    }

    /**
     * Shared visibility rule for the render layer and action-bar fallbacks. A feedback message is
     * only suppressed when this exact frame could draw the HUD; otherwise the message would be
     * lost while a screen, F1, spectator mode or a dead player hides the layer.
     */
    public static boolean isVisibleNow() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null && minecraft.level != null
                && minecraft.screen == null && !minecraft.options.hideGui
                && !player.isSpectator() && !player.isDeadOrDying()
                && ClientConfig.hudEnabled != null && ClientConfig.hudEnabled.get()
                && ClientEquipmentView.isFor(player)
                && ClientEquipmentView.hasScanAbility();
    }

    public static boolean canShowFeedback() {
        return isVisibleNow();
    }

    public static void render(GuiGraphics graphics) {
        Entry current = entry;
        if (current == null || !isVisibleNow()) {
            return;
        }
        Layout currentLayout = layout(graphics.guiWidth(), graphics.guiHeight());
        if (currentLayout == null) {
            return;
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.HUD_DRAW);
        try {
            draw(graphics, current, currentLayout);
            RenderProfiler.recordHudDraw();
        } finally {
            RenderProfiler.end(ProfileSession.Probe.HUD_DRAW, start);
        }
    }

    private static void draw(GuiGraphics graphics, Entry current, Layout currentLayout) {
        graphics.pose().pushPose();
        graphics.pose().translate(currentLayout.x(), currentLayout.y(), 0.0F);
        graphics.pose().scale(currentLayout.scale(), currentLayout.scale(), 1.0F);
        int width = currentLayout.width();
        int height = currentLayout.height();
        graphics.fill(0, 0, width, height, COLOR_BACKGROUND);
        graphics.fill(0, 0, width, 1, current.accent);
        graphics.fill(0, height - 1, width, height, current.accent);
        graphics.fill(0, 0, 1, height, current.accent);
        graphics.fill(width - 1, 0, width, height, current.accent);

        graphics.renderItem(current.icon, ICON_OFFSET, ICON_OFFSET);
        if (current.ratio > 0.0F) {
            int mask = Math.round((PANEL - ICON_OFFSET * 2) * current.ratio);
            graphics.fill(ICON_OFFSET, ICON_OFFSET, ICON_OFFSET + PANEL - ICON_OFFSET * 2,
                    ICON_OFFSET + mask, 0xAA081020);
        }
        if (!current.cooldownLabel.isEmpty()) {
            Minecraft minecraft = Minecraft.getInstance();
            int textWidth = minecraft.font.width(current.cooldownLabel);
            graphics.drawString(minecraft.font, current.cooldownLabel,
                    ICON_OFFSET + (PANEL - ICON_OFFSET * 2 - textWidth) / 2,
                    ICON_OFFSET + 5, 0xFFFFFFFF, true);
        }
        if (current.status == Status.DURABILITY || current.status == Status.DISABLED) {
            graphics.fill(ICON_OFFSET, PANEL - ICON_OFFSET - 1,
                    PANEL - ICON_OFFSET, PANEL - ICON_OFFSET, current.accent);
        }

        graphics.enableScissor(currentLayout.x() + Math.round(TEXT_X * currentLayout.scale()),
                currentLayout.y() + Math.round(2 * currentLayout.scale()),
                currentLayout.x() + Math.round((TEXT_X + TEXT_WIDTH) * currentLayout.scale()),
                currentLayout.y() + Math.round(12 * currentLayout.scale()));
        graphics.drawString(Minecraft.getInstance().font, current.statusText, TEXT_X, 2,
                COLOR_TEXT, true);
        graphics.disableScissor();

        graphics.drawString(Minecraft.getInstance().font, keyLabel, TEXT_X, 11, COLOR_MUTED, false);
        if (current.showResult && current.resultText != null) {
            graphics.drawString(Minecraft.getInstance().font, current.resultText, ICON_OFFSET,
                    PANEL + 1, COLOR_MUTED, false);
        }
        graphics.pose().popPose();
    }

    private static Layout layout(int screenWidth, int screenHeight) {
        ClientConfig.HudAnchor anchor = ClientConfig.hudAnchor.get();
        int offsetX = ClientConfig.hudOffsetX.get();
        int offsetY = ClientConfig.hudOffsetY.get();
        double scale = ClientConfig.hudScale.get();
        boolean showResult = entry != null && entry.showResult;
        if (layoutValid && layoutScreenWidth == screenWidth && layoutScreenHeight == screenHeight
                && Double.compare(layoutScale, scale) == 0 && layoutAnchor == anchor
                && layoutOffsetX == offsetX && layoutOffsetY == offsetY
                && layoutKeyWidth == keyLabelWidth && layoutShowResult == showResult) {
            return layout;
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.HUD_LAYOUT);
        try {
            layout = buildLayout(screenWidth, screenHeight, scale, anchor, offsetX, offsetY,
                    keyLabelWidth, showResult);
            layoutScreenWidth = screenWidth;
            layoutScreenHeight = screenHeight;
            layoutScale = scale;
            layoutAnchor = anchor;
            layoutOffsetX = offsetX;
            layoutOffsetY = offsetY;
            layoutKeyWidth = keyLabelWidth;
            layoutShowResult = showResult;
            layoutValid = true;
            RenderProfiler.recordHudLayout();
            return layout;
        } finally {
            RenderProfiler.end(ProfileSession.Probe.HUD_LAYOUT, start);
        }
    }

    private static Layout buildLayout(int screenWidth, int screenHeight, double scale,
            ClientConfig.HudAnchor anchor, int offsetX, int offsetY, int keyWidth,
            boolean showResult) {
        int textWidth = Math.max(40, Math.min(TEXT_WIDTH, keyWidth + 2));
        int baseWidth = Math.min(TEXT_X + textWidth + 2, 110);
        int baseHeight = showResult ? PANEL + 11 : PANEL;
        int width = (int) Math.ceil(baseWidth * scale);
        int height = (int) Math.ceil(baseHeight * scale);
        int x;
        int y;
        switch (anchor) {
            case HOTBAR_RIGHT -> {
                x = screenWidth / 2 + 91 + 4;
                y = screenHeight - PANEL;
                if (x + width > screenWidth - 2) {
                    x = Math.max(2, screenWidth - width - 2);
                    y = screenHeight - height - 2;
                }
            }
            case HOTBAR_LEFT -> {
                x = screenWidth / 2 - 91 - 4 - width;
                y = screenHeight - PANEL;
                if (x < 2) {
                    x = 2;
                    y = screenHeight - height - 2;
                }
            }
            case TOP_LEFT -> {
                x = 2;
                y = 2;
            }
            case TOP_RIGHT -> {
                x = screenWidth - width - 2;
                y = 2;
            }
            case BOTTOM_LEFT -> {
                x = 2;
                y = screenHeight - height - 2;
            }
            case BOTTOM_RIGHT -> {
                x = screenWidth - width - 2;
                y = screenHeight - height - 2;
            }
            default -> throw new IllegalStateException("Unhandled HUD anchor " + anchor);
        }
        x = clamp(x + Math.round(offsetX * (float) scale), 2, Math.max(2, screenWidth - width - 2));
        y = clamp(y + Math.round(offsetY * (float) scale), 2, Math.max(2, screenHeight - height - 2));
        return new Layout(x, y, width, height, (float) scale);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Entry(String sourceKey, ItemStack icon, Status status, Component statusText,
            Component resultText, float ratio, int accent, String cooldownLabel,
            boolean showResult) {
    }

    private record Layout(int x, int y, int width, int height, float scale) {
    }

    private enum Status {
        READY,
        COOLDOWN,
        REQUESTING,
        PROCESSING,
        DURABILITY,
        SYNCING,
        DISABLED,
        FEEDBACK
    }

    private enum ResultMode {
        NONE,
        EMPTY,
        NOT_LOADED,
        TIME
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER_ID,
                    (graphics, deltaTracker) -> render(graphics));
        }
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void registerCommands(RegisterClientCommandsEvent event) {
            event.getDispatcher().register(net.minecraft.commands.Commands.literal("lrarmorhud")
                    .then(net.minecraft.commands.Commands.literal("reset").executes(context -> {
                        ClientConfig.resetHud();
                        context.getSource().sendSystemMessage(
                                Component.translatable("command.lrarmor.hud.reset"));
                        return 1;
                    })));
        }
    }
}
