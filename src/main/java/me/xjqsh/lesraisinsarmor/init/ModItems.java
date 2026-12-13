package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class ModItems {
    public static final int PLACEHOLDER_DURABILITY = 128;
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(LesRaisinsArmor.MOD_ID);

    public static final DeferredItem<Item> TEST_PLUGIN =
            REGISTER.register("test_plugin", () -> new Item(new Item.Properties()));

    static {
        registerInBatch("armored_chemical");
        registerInBatch("attacker", ModEffects.TOUGH);
        registerInBatch("chemical_protective");
        registerInBatch("defender", ModEffects.HEAVY_ARMOR);
        registerInBatch("medical", ModEffects.RESCUE);
        registerInBatch("scout", ModEffects.LIGHT_LEG);
        registerInBatch("sniper");
        registerInBatch("dea_armed");
        registerInBatch("dea");
        registerInBatch("atf");
        registerInBatch("atf_vest");
        registerInBatch("irs");
        registerInBatch("fbi");
        registerInBatch("fbi_armed");
        registerInBatch("joker");
        registerSingle(ArmorItem.Type.HELMET, "joker_armed");
        registerSingle(ArmorItem.Type.CHESTPLATE, "joker_armed");
    }

    public static void registerSingle(ArmorItem.Type slotType, String name) {
        register(name, slotType, null);
    }

    public static void registerInBatch(String name) {
        registerInBatch(name, null);
    }

    public static void registerInBatch(String name, @Nullable Supplier<MobEffect> supplier) {
        for (ArmorItem.Type slotType : ArmorSlots.HUMANOID) {
            register(name, slotType, supplier);
        }
    }

    private static void register(String name, ArmorItem.Type slotType, @Nullable Supplier<MobEffect> supplier) {
        REGISTER.register(name + "_" + slotType.getName(), () -> new LrArmorItem(
                name, slotType, new Item.Properties().durability(PLACEHOLDER_DURABILITY), supplier));
    }
}
