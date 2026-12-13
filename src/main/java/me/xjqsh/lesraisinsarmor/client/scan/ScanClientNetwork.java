package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.hud.AbilityHud;
import me.xjqsh.lesraisinsarmor.network.AbilityConfigPayload;
import me.xjqsh.lesraisinsarmor.network.ScanClientHooks;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Installs the client-only result, feedback and effective-config handlers after client setup. */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ScanClientNetwork {
    private ScanClientNetwork() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ScanClientHooks.installResult(ScanClientState::accept);
            ScanClientHooks.installFeedback(ScanClientNetwork::handleFeedback);
            ScanClientHooks.installConfig(ScanClientNetwork::handleConfig);
        });
    }

    private static void handleFeedback(ScanFeedbackPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        switch (payload.kind()) {
            case STARTED -> ScanRequestTracker.acceptedFeedback(payload.session(),
                    minecraft.level.dimension().location().toString(),
                    payload.dimension().map(Object::toString).orElse(""),
                    payload.waitTicks(), now);
            case DENIED -> {
                ScanRequestTracker.deniedFeedback(payload.session(), payload.reason(), now);
                showFallback(payload.reason());
            }
            case CANCELLED -> {
                ScanRequestTracker.cancelledFeedback(payload.session(), payload.reason(), now);
                showFallback(payload.reason());
            }
        }
    }

    private static void showFallback(ScanFeedbackPayload.Reason reason) {
        if (reason == null || reason == ScanFeedbackPayload.Reason.NONE || AbilityHud.canShowFeedback()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(Component.translatable(reason.translationKey())
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    /** Effect config is accepted before the next client tick; no world-state mutation happens here. */
    public static void handleConfig(AbilityConfigPayload payload) {
        ClientEquipmentView.acceptServerRules(payload);
    }
}
