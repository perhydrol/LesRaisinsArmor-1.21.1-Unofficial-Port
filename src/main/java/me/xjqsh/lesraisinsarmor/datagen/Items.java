package me.xjqsh.lesraisinsarmor.datagen;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataGenerator;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public class Items {
    @SubscribeEvent
    public static void dataGen(GatherDataEvent event) {
        event.getGenerator().addProvider(true, new ItemModels(event.getGenerator(), event.getExistingFileHelper()));
        event.getGenerator().addProvider(event.includeServer(), new ArmorItemTagsProvider(event));
        event.getGenerator().addProvider(true, new ArmorDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(true, new SuitDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(true,
                new ArmorRecipeProvider(event.getGenerator().getPackOutput(), event.getLookupProvider()));
    }

    public static class ItemModels extends ItemModelProvider {
        public ItemModels(DataGenerator generator, ExistingFileHelper existingFileHelper) {
            super(generator.getPackOutput(), LesRaisinsArmor.MOD_ID, existingFileHelper);
        }

        @Override
        protected void registerModels() {
            BuiltInRegistries.ITEM.entrySet().stream()
                    .filter(entry -> LesRaisinsArmor.MOD_ID.equals(entry.getKey().location().getNamespace()))
                    .forEach(entry -> {
                        String path = entry.getKey().location().getPath();
                        getBuilder(path)
                                .parent(getExistingFile(mcLoc("item/generated")))
                                .texture("layer0", ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "item/" + path));
                    });
        }
    }
}
