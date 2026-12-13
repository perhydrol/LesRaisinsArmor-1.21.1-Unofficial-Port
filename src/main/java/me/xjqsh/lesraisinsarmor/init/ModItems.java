package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final int PLACEHOLDER_DURABILITY = 128;
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(LesRaisinsArmor.MOD_ID);

    public static final DeferredItem<Item> TEST_PLUGIN =
            REGISTER.register("test_plugin", () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> REINFORCED_PLATE =
            REGISTER.register("reinforced_plate", () -> new Item(new Item.Properties()));

    static {
        registerInBatch("armored_chemical");
        registerInBatch("attacker");
        registerInBatch("chemical_protective");
        registerInBatch("defender");
        registerInBatch("medical");
        registerInBatch("scout");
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
        register(name, slotType);
    }

    public static void registerInBatch(String name) {
        for (ArmorItem.Type slotType : ArmorSlots.HUMANOID) {
            register(name, slotType);
        }
    }

    private static void register(String name, ArmorItem.Type slotType) {
        REGISTER.register(name + "_" + slotType.getName(), () -> new LrArmorItem(
                name, slotType, new Item.Properties().durability(PLACEHOLDER_DURABILITY)));
    }
}
