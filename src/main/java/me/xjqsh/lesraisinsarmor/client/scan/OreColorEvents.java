package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** Client-only colour cache invalidation and deferred rebuild scheduling. */
@OnlyIn(Dist.CLIENT)
public final class OreColorEvents {
    private OreColorEvents() {
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
    public static final class Game {
        private Game() {
        }

        @SubscribeEvent
        public static void onTagsUpdated(TagsUpdatedEvent event) {
            OreColorService.markDirty();
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            OreColorService.tick();
        }
    }

    @EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT,
            bus = EventBusSubscriber.Bus.MOD)
    public static final class Mod {
        private Mod() {
        }

        @SubscribeEvent
        public static void onBakingCompleted(ModelEvent.BakingCompleted event) {
            OreColorService.onModelsBaked();
        }
    }
}
