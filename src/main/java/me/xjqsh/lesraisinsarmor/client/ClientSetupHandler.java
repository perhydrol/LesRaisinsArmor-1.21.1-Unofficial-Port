package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileClientEvents;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorAnimationState;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorRenderMode;
import me.xjqsh.lesraisinsarmor.client.resource.ArmorRenderConfigManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientSetupHandler {
    @SubscribeEvent
    public static void onAddResourceListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(ArmorRenderConfigManager.getInstance());
        event.registerReloadListener(new ArmorAnimationState());
        event.registerReloadListener(new ProfileClientEvents.ReloadListener());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> LesRaisinsArmor.LOGGER.info("Armor render mode: {}",
                ArmorRenderMode.current().id()));
    }
}
