package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileClientEvents;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorAnimationState;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorRenderMode;
import me.xjqsh.lesraisinsarmor.client.resource.ArmorRenderConfigManager;
import me.xjqsh.lesraisinsarmor.compat.epicfight.EpicFightClientCompat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientSetupHandler {
    private static final String EPIC_FIGHT_MOD_ID = "epicfight";

    @SubscribeEvent
    public static void onAddResourceListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(ArmorRenderConfigManager.getInstance());
        event.registerReloadListener(new ArmorAnimationState());
        event.registerReloadListener(new ProfileClientEvents.ReloadListener());
        event.registerReloadListener(new me.xjqsh.lesraisinsarmor.client.scan.ScanReloadListener());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            LesRaisinsArmor.LOGGER.info("Armor render mode: {}", ArmorRenderMode.current().id());
            me.xjqsh.lesraisinsarmor.client.scan.OreColorService.init();
            if (ModList.get().isLoaded("iris")) {
                LesRaisinsArmor.LOGGER.info("Iris public API available: {}",
                        me.xjqsh.lesraisinsarmor.compat.iris.IrisCompat.isAvailable());
            }
            if (ModList.get().isLoaded(EPIC_FIGHT_MOD_ID)) {
                try {
                    EpicFightClientCompat.init();
                } catch (RuntimeException | LinkageError error) {
                    LesRaisinsArmor.LOGGER.warn(
                            "Epic Fight compatibility could not be enabled", error);
                }
            }
        });
    }
}
