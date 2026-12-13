package me.xjqsh.lesraisinsarmor.client.scan;

import com.mojang.blaze3d.platform.InputConstants;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.network.ScanRequestPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side scan intent. The edge-triggered key only sends an empty request; the server checks
 * eligibility, cooldown and durability.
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
            while (SCAN_KEY.consumeClick()) {
                if (minecraft.player == null || minecraft.screen != null) {
                    continue;
                }
                PacketDistributor.sendToServer(ScanRequestPayload.INSTANCE);
            }
            ScanClientState.tick();
        }

        @SubscribeEvent
        public static void onLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            ScanClientState.clear();
        }
    }
}
