package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.network.ScanClientHooks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Installs the client-only result handler after the client setup thread is ready. */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ScanClientNetwork {
    private ScanClientNetwork() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ScanClientHooks.install(ScanClientState::accept));
    }
}
