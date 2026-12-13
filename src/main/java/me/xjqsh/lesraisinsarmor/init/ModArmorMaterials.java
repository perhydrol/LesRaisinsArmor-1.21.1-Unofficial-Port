package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

/**
 * A single registered base material. Per-item defense, toughness, durability and repair values
 * come from the {@code lrarmor:armor} data map; this material only keeps the vanilla fallback.
 */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> REGISTER =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, LesRaisinsArmor.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> DEFAULT = REGISTER.register("default",
            () -> new ArmorMaterial(
                    Map.of(
                            ArmorItem.Type.HELMET, 1,
                            ArmorItem.Type.CHESTPLATE, 2,
                            ArmorItem.Type.LEGGINGS, 3,
                            ArmorItem.Type.BOOTS, 1),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "dea"))),
                    0.0F,
                    0.0F));

    private ModArmorMaterials() {
    }
}
