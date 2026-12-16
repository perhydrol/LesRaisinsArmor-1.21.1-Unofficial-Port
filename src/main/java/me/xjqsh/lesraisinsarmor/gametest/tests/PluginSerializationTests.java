package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.handler.RuntimeSelfCheck;
import net.minecraft.gametest.framework.GameTest;

/**
 * In-world regression for the shared runtime self-check with the real item and component
 * registries loaded. Numeric armor content lives in {@link ArmorContentTests} so balance changes
 * do not masquerade as codec failures.
 */
@GameTestGroup(path = "selfcheck")
public class PluginSerializationTests {
    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void serializationChecksPassWithRealRegistries(ModGameTestHelper helper) {
        RuntimeSelfCheck.SerializationResult result =
                RuntimeSelfCheck.checkSerialization(helper.getLevel().registryAccess());
        helper.assertTrue(result.persistence(), "InstalledPlugins NBT round trip failed");
        helper.assertTrue(result.networkRoundTrip(), "InstalledPlugins network round trip failed");
        helper.assertTrue(result.copyIsolated(), "plugin copy should be detached");
        helper.assertTrue(result.stateRoundTrip(), "EffectStates round trip failed");
        helper.assertTrue(result.nestedRejected(), "nested plugins must be rejected");
        helper.assertTrue(result.limitRejected(), "entry limit must be enforced");
        helper.assertTrue(result.armorComponentPersisted(), "armor components should persist");
        helper.assertTrue(result.armorComponentNetwork(), "armor components should survive the network");
        helper.succeed();
    }
}
