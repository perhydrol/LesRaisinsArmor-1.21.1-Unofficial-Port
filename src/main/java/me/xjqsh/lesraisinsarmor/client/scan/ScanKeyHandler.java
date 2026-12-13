package me.xjqsh.lesraisinsarmor.client.scan;

import com.mojang.blaze3d.platform.InputConstants;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.hud.AbilityHud;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import me.xjqsh.lesraisinsarmor.network.ScanRequestPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side scan intent. The edge-triggered key only sends an empty request; the server checks
 * eligibility, cooldown and durability. The same tick drives the shared loadout view, request
 * lifecycle, HUD layout state and result expiry. Rendering never sends packets.
 */
@OnlyIn(Dist.CLIENT)
public final class ScanKeyHandler {
    public static final KeyMapping SCAN_KEY = new KeyMapping(
            "key.lrarmor.scan", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.lrarmor");

    private ScanKeyHandler() {
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(SCAN_KEY);
        }
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player != null && minecraft.level != null) {
                ClientEquipmentView.tick(player);
                long now = minecraft.level.getGameTime();
                if (player.isDeadOrDying()) {
                    ScanRequestTracker.clearTransient(now);
                    ScanClientState.clear();
                } else {
                    ScanRequestTracker.tick(now);
                }
                AbilityHud.tick(minecraft);
                ScanClientState.tick();
            }
            while (SCAN_KEY.consumeClick()) {
                sendRequest(minecraft);
            }
        }

        private static void sendRequest(Minecraft minecraft) {
            LocalPlayer player = minecraft.player;
            if (player == null || minecraft.level == null || minecraft.screen != null) {
                return;
            }
            ClientPacketListener connection = minecraft.getConnection();
            if (connection == null || !connection.hasChannel(ScanRequestPayload.TYPE)) {
                ScanRequestTracker.localFeedback(ScanFeedbackPayload.Reason.INCOMPATIBLE,
                        minecraft.level.getGameTime());
                return;
            }
            if (ScanRequestTracker.hasPending()) {
                return;
            }
            var ability = ClientEquipmentView.scanAbility();
            String sourceKey = ability == null ? null : ability.stableKey();
            boolean expectStarted = connection.hasChannel(ScanFeedbackPayload.TYPE);
            if (ScanRequestTracker.beginRequest(minecraft.level.getGameTime(), sourceKey,
                    expectStarted)) {
                PacketDistributor.sendToServer(ScanRequestPayload.INSTANCE);
            }
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ScanClientState.reset();
            ScanRequestTracker.resetConnection();
            ClientEquipmentView.clear();
            EquipmentCatalog.invalidate();
        }

        @SubscribeEvent
        public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
            ScanRequestTracker.resetConnection();
            ClientEquipmentView.invalidate();
        }

        @SubscribeEvent
        public static void onClone(ClientPlayerNetworkEvent.Clone event) {
            if (event.getNewPlayer().level() != null) {
                ScanRequestTracker.clearTransient(event.getNewPlayer().level().getGameTime());
            } else {
                ScanRequestTracker.clearTransient(0L);
            }
            ScanClientState.clear();
            ClientEquipmentView.invalidate();
        }

        @SubscribeEvent
        public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
            if (event.getEntity() instanceof LocalPlayer
                    && ArmorSlots.EQUIPMENT.contains(event.getSlot())) {
                ClientEquipmentView.invalidate();
            }
        }

        @SubscribeEvent
        public static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
            if (event.getCause() == DataMapsUpdatedEvent.UpdateCause.CLIENT_SYNC) {
                ClientEquipmentView.invalidate();
                EquipmentCatalog.invalidate();
            }
        }

        @SubscribeEvent
        public static void onRecipesUpdated(RecipesUpdatedEvent event) {
            // The synchronized suit registry may arrive with the same update round.
            EquipmentCatalog.invalidate();
            ClientEquipmentView.invalidate();
        }
    }
}
