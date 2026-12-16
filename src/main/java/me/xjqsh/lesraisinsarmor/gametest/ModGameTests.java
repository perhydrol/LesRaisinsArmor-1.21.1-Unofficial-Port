package me.xjqsh.lesraisinsarmor.gametest;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.gametest.tests.ArmorContentTests;
import me.xjqsh.lesraisinsarmor.gametest.tests.EquipmentCommitTests;
import me.xjqsh.lesraisinsarmor.gametest.tests.PluginSerializationTests;
import me.xjqsh.lesraisinsarmor.gametest.tests.ScanServiceTests;
import me.xjqsh.lesraisinsarmor.gametest.tests.SmokeTests;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.Collection;

/**
 * Entry point of the GameTest harness: registers the generator and lists the holder classes
 * whose {@code @GameTest} methods are collected by {@link ModTestFunction}.
 *
 * <p>Runs only when the game detects a test environment ({@code runGameTestServer} or
 * {@code neoforge.enableGameTest=true}), never in production.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public class ModGameTests {
    private static final Class<?>[] HOLDERS = {
            SmokeTests.class,
            PluginSerializationTests.class,
            ArmorContentTests.class,
            EquipmentCommitTests.class,
            ScanServiceTests.class
    };

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        event.register(ModGameTests.class);
    }

    @GameTestGenerator
    public static Collection<TestFunction> generateTests() {
        return ModTestFunction.getTestsFrom(HOLDERS);
    }
}
