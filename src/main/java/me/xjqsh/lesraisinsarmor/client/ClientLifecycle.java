package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.hud.AbilityHud;
import me.xjqsh.lesraisinsarmor.client.scan.ScanClientState;
import me.xjqsh.lesraisinsarmor.client.scan.ScanKeyHandler;
import me.xjqsh.lesraisinsarmor.client.scan.ScanRequestTracker;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;

/**
 * Single client lifecycle coordinator. One tick entry advances the loadout view, request and
 * death state, HUD state and result expiry in the established order, then consumes scan key input.
 * Connection, respawn, data-map and recipe events only mark the affected caches dirty or clear
 * session state; no public entry point accepts a {@code LocalPlayer}.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public final class ClientLifecycle {
    private ClientLifecycle() {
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
        ScanKeyHandler.consumeInput(minecraft);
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
    public static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
        if (event.getCause() == DataMapsUpdatedEvent.UpdateCause.CLIENT_SYNC) {
            ClientEquipmentView.invalidate();
            EquipmentCatalog.invalidate();
        }
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        // The synchronized suit registry may arrive in the same update round as data maps.
        EquipmentCatalog.invalidate();
        ClientEquipmentView.invalidate();
    }
}
