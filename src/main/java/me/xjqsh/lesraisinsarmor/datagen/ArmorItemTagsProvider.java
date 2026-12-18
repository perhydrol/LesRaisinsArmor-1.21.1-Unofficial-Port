package me.xjqsh.lesraisinsarmor.datagen;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ArmorItemTagsProvider extends IntrinsicHolderTagsProvider<Item> {
    public ArmorItemTagsProvider(GatherDataEvent event) {
        super(event.getGenerator().getPackOutput(), Registries.ITEM, event.getLookupProvider(),
                item -> BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow(),
                LesRaisinsArmor.MOD_ID, event.getExistingFileHelper());
    }

    @Override
    protected void addTags(HolderLookup.Provider lookup) {
        for (var entry : ModItems.REGISTER.getEntries()) {
            if (!(entry.get() instanceof LrArmorItem armor)) {
                continue;
            }
            var slotTag = switch (armor.getType()) {
                case HELMET -> ItemTags.HEAD_ARMOR_ENCHANTABLE;
                case CHESTPLATE -> ItemTags.CHEST_ARMOR_ENCHANTABLE;
                case LEGGINGS -> ItemTags.LEG_ARMOR_ENCHANTABLE;
                case BOOTS -> ItemTags.FOOT_ARMOR_ENCHANTABLE;
                case BODY -> throw new IllegalStateException("Unexpected body armor: " + entry.getId());
            };
            tag(slotTag).add(armor);
            tag(ItemTags.DURABILITY_ENCHANTABLE).add(armor);
            tag(ItemTags.EQUIPPABLE_ENCHANTABLE).add(armor);
        }
    }
}
