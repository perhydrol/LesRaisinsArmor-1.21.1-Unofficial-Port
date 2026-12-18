package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.handler.RuntimeSelfCheck;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

import java.util.Map;

/**
 * Content regression for concrete armor values, separated from the codec checks so tuning a
 * number only fails the content test it belongs to.
 */
@GameTestGroup(path = "content")
public class ArmorContentTests {
    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void armorEnchantmentsMatchSlot(ModGameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var pool = registry.getTag(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow();
        var slots = Map.of(
                ArmorItem.Type.HELMET, ItemTags.HEAD_ARMOR_ENCHANTABLE,
                ArmorItem.Type.CHESTPLATE, ItemTags.CHEST_ARMOR_ENCHANTABLE,
                ArmorItem.Type.LEGGINGS, ItemTags.LEG_ARMOR_ENCHANTABLE,
                ArmorItem.Type.BOOTS, ItemTags.FOOT_ARMOR_ENCHANTABLE);
        helper.assertTrue(new ItemStack(Items.IRON_HELMET).is(ItemTags.HEAD_ARMOR_ENCHANTABLE),
                "Vanilla helmet tag must survive data loading");
        var mending = registry.getHolderOrThrow(Enchantments.MENDING);
        helper.assertTrue(!pool.contains(mending),
                "Mending must stay outside the enchanting table pool");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        int checked = 0;
        for (var entry : ModItems.REGISTER.getEntries()) {
            if (!(entry.get() instanceof LrArmorItem armor)) {
                continue;
            }
            checked++;
            var stack = new ItemStack(armor);
            slots.forEach((type, tag) -> helper.assertTrue(stack.is(tag) == (armor.getType() == type),
                    entry.getId() + " incorrect membership in " + tag));
            helper.assertTrue(stack.isEnchantable() && stack.getEnchantmentValue() > 0,
                    entry.getId() + " cannot enter the enchanting table");
            var candidates = EnchantmentHelper.getAvailableEnchantmentResults(10, stack, pool.stream())
                    .stream().map(result -> result.enchantment).toList();
            helper.assertTrue(candidates.contains(registry.getHolderOrThrow(Enchantments.PROTECTION))
                            && candidates.contains(registry.getHolderOrThrow(Enchantments.UNBREAKING)),
                    entry.getId() + " missing protection or unbreaking at power 10");
            var anvil = new AnvilMenu(0, player.getInventory());
            anvil.getSlot(0).set(stack);
            anvil.getSlot(1).set(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(mending, 1)));
            helper.assertTrue(anvil.getSlot(2).getItem().getEnchantmentLevel(mending) == 1,
                    entry.getId() + " missing mending on anvil output");
            helper.assertTrue(!stack.supportsEnchantment(registry.getHolderOrThrow(Enchantments.SHARPNESS)),
                    entry.getId() + " should reject sharpness");
            helper.assertTrue(stack.supportsEnchantment(registry.getHolderOrThrow(Enchantments.RESPIRATION))
                            == (armor.getType() == ArmorItem.Type.HELMET),
                    entry.getId() + " incorrect respiration compatibility");
            helper.assertTrue(stack.supportsEnchantment(registry.getHolderOrThrow(Enchantments.FEATHER_FALLING))
                            == (armor.getType() == ArmorItem.Type.BOOTS),
                    entry.getId() + " incorrect feather falling compatibility");
        }
        helper.assertTrue(checked > 0, "No registered armor tested");
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void medicalChestplateMatchesContentValues(ModGameTestHelper helper) {
        helper.assertTrue(RuntimeSelfCheck.checkArmorContent(),
                "medical_chestplate durability, enchantment and data map definition should match");
        helper.succeed();
    }
}
