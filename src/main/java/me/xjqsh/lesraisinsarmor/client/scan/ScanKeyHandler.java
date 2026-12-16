package me.xjqsh.lesraisinsarmor.client.scan;

import com.mojang.blaze3d.platform.InputConstants;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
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
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side scan key registration and input handling. The edge-triggered key only sends an empty
 * request; the server checks eligibility, cooldown and durability. Per-tick view, request, HUD and
 * result updates are driven by {@link me.xjqsh.lesraisinsarmor.client.ClientLifecycle}, which calls
 * {@link #consumeInput(Minecraft)} last.
 */
@OnlyIn(Dist.CLIENT)
public final class ScanKeyHandler {
    public static final KeyMapping SCAN_KEY = new KeyMapping(
            "key.lrarmor.scan", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.lrarmor");

    private ScanKeyHandler() {
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(SCAN_KEY);
        }
    }

    /** Consumes queued scan key clicks. Called after the other client tick state updates. */
    public static void consumeInput(Minecraft minecraft) {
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
}
