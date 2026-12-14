package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Canary tests for the harness itself: structure loading, mod registration and the mock player path.
 * Gameplay tests should live next to this class and be added to {@link me.xjqsh.lesraisinsarmor.gametest.ModGameTests}.
 */
@GameTestGroup(path = "smoke")
public class SmokeTests {
    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void platformLoadsAndModContentIsRegistered(ModGameTestHelper helper) {
        // The structure block sits one block below the template's north-west corner, so relative
        // y=1 is the template's bottom layer.
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 1, 1));

        ResourceLocation helmetId = ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, "attacker_helmet");
        Item helmet = BuiltInRegistries.ITEM.get(helmetId);
        helper.assertTrue(helmet instanceof LrArmorItem, helmetId + " should be an LrArmorItem");
        helper.assertTrue(((LrArmorItem) helmet).getType() == ArmorItem.Type.HELMET,
                helmetId + " should be a helmet");

        // Mock players are not added to the level, but inventory and item access work.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        helper.assertFalse(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                "mock player should hold the equipped helmet");

        helper.succeed();
    }
}
