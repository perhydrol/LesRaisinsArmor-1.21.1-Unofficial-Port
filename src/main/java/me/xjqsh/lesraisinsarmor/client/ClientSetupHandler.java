package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.renderer.ArmorClientExtensions;
import me.xjqsh.lesraisinsarmor.client.resource.ArmorRenderConfigManager;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientSetupHandler {
    @SubscribeEvent
    public static void onAddResourceListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(ArmorRenderConfigManager.getInstance());
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        for (var holder : ModItems.REGISTER.getEntries()) {
            Item item = holder.get();
            if (item instanceof LrArmorItem armor) {
                event.registerItem(new ArmorClientExtensions(armor), item);
            }
        }
    }
}
