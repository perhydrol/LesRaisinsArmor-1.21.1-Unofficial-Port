package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.handler.RuntimeSelfCheck;
import net.minecraft.gametest.framework.GameTest;

/**
 * Content regression for concrete armor values, separated from the codec checks so tuning a
 * number only fails the content test it belongs to.
 */
@GameTestGroup(path = "content")
public class ArmorContentTests {
    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void medicalChestplateMatchesContentValues(ModGameTestHelper helper) {
        helper.assertTrue(RuntimeSelfCheck.checkArmorContent(),
                "medical_chestplate durability, enchantment and data map definition should match");
        helper.succeed();
    }
}
