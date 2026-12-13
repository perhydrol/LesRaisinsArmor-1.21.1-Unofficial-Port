package me.xjqsh.lesraisinsarmor.data;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Registry data map types. Armor definitions and plugin definitions are separate tables so a
 * plugin can be queried without going through a specific armor piece. Suit definitions use the
 * separate synchronized data-pack registry in {@link ModRegistries}.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class ModDataMaps {
    public static final ResourceLocation ARMOR_ID = id("armor");
    public static final ResourceLocation PLUGIN_ID = id("plugin");

    public static final DataMapType<Item, ArmorDefinition> ARMOR = DataMapType
            .builder(ARMOR_ID, Registries.ITEM, ArmorDefinition.CODEC)
            .synced(ArmorDefinition.CODEC, true)
            .build();

    public static final DataMapType<Item, PluginDefinition> PLUGIN = DataMapType
            .builder(PLUGIN_ID, Registries.ITEM, PluginDefinition.CODEC)
            .synced(PluginDefinition.CODEC, true)
            .build();

    private ModDataMaps() {
    }

    @SubscribeEvent
    public static void register(RegisterDataMapTypesEvent event) {
        event.register(ARMOR);
        event.register(PLUGIN);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
