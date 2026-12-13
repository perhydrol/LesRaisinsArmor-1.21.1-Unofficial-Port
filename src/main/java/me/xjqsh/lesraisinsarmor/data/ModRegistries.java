package me.xjqsh.lesraisinsarmor.data;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * Data-pack registries owned by the mod. Suit definitions are synchronized to clients so tooltips
 * and server-side effect resolution read the same data after a reload.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class ModRegistries {
    public static final ResourceKey<Registry<SuitDefinition>> SUIT = ResourceKey.createRegistryKey(
            ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "suit"));

    private ModRegistries() {
    }

    @SubscribeEvent
    public static void registerDataPackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(SUIT, SuitDefinition.CODEC, SuitDefinition.CODEC);
    }
}
