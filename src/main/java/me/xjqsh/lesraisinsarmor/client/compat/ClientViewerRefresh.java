package me.xjqsh.lesraisinsarmor.client.compat;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Stable client event bridge for optional viewer adapters. Viewers register actions here instead of
 * dynamically registering game-bus listeners during viewer startup. The static subscriber is always
 * loaded on the client and contains no viewer types.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public final class ClientViewerRefresh {
    private static Runnable screenAction = () -> {
    };
    private static Runnable reloadAction = () -> {
    };
    private static Runnable loginAction = () -> {
    };

    private ClientViewerRefresh() {
    }

    public static void set(Runnable screen, Runnable reload, Runnable login) {
        screenAction = screen == null ? () -> {
        } : screen;
        reloadAction = reload == null ? () -> {
        } : reload;
        loginAction = login == null ? () -> {
        } : login;
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        screenAction.run();
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        reloadAction.run();
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        loginAction.run();
    }
}
