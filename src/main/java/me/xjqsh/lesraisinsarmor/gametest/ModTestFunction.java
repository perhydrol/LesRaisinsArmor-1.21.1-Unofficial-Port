package me.xjqsh.lesraisinsarmor.gametest;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Reflection-based collector that turns {@link GameTest} methods into {@link TestFunction}s,
 * adding {@link GameTestGroup} and {@link ModGameTestHelper} support.
 *
 * <p>Signature mistakes (non-static, wrong return type, wrong parameter) fail at registration
 * time instead of in the middle of a server run.
 *
 * <p>Copied from Create's {@code CreateTestFunction} (MIT) and adapted to this mod.
 */
public class ModTestFunction {
    /**
     * Test functions keyed by their full class-and-method name, for structure blocks and {@code /test runthis}.
     */
    public static final Map<String, ModTestFunction> NAMES_TO_FUNCTIONS = new HashMap<>();

    public final String fullName;
    public final String simpleName;
    public final TestFunction testFunction;

    protected ModTestFunction(String fullName, String simpleName, String batchName, String structureName,
                              Rotation rotation, int maxTicks, long setupTicks, boolean required,
                              int maxAttempts, int requiredSuccesses, Consumer<GameTestHelper> function) {
        this.testFunction = new TestFunction(batchName, simpleName, structureName, rotation, maxTicks, setupTicks,
                required, false, maxAttempts, requiredSuccesses, true, function);
        this.fullName = fullName;
        this.simpleName = simpleName;
        NAMES_TO_FUNCTIONS.put(fullName, this);
    }

    /**
     * Collects every {@link GameTest} method declared by the given holder classes.
     */
    public static Collection<TestFunction> getTestsFrom(Class<?>... classes) {
        return Stream.of(classes)
                .map(Class::getDeclaredMethods)
                .flatMap(Stream::of)
                .map(ModTestFunction::of)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(TestFunction::testName))
                .toList();
    }

    @Nullable
    public static TestFunction of(Method method) {
        GameTest gameTest = method.getAnnotation(GameTest.class);
        if (gameTest == null) {
            return null;
        }

        Class<?> owner = method.getDeclaringClass();
        GameTestGroup group = owner.getAnnotation(GameTestGroup.class);
        String simpleName = owner.getSimpleName() + '.' + method.getName();
        validateTestMethod(method, gameTest, owner, group, simpleName);

        String structure = "%s:gametest/%s/%s".formatted(group.namespace(), group.path(), gameTest.template());
        Rotation rotation = StructureUtils.getRotationForRotationSteps(gameTest.rotationSteps());
        String fullName = owner.getName() + '.' + method.getName();

        return new ModTestFunction(
                fullName, simpleName, gameTest.batch(), structure, rotation, gameTest.timeoutTicks(),
                gameTest.setupTicks(), gameTest.required(), gameTest.attempts(), gameTest.requiredSuccesses(),
                run(fullName, asConsumer(method))
        ).testFunction;
    }

    private static void validateTestMethod(Method method, GameTest gameTest, Class<?> owner,
                                           GameTestGroup group, String simpleName) {
        if (gameTest.template().isEmpty()) {
            throw new IllegalArgumentException(simpleName + " must provide a template structure");
        }
        if (!Modifier.isStatic(method.getModifiers())) {
            throw new IllegalArgumentException(simpleName + " must be static");
        }
        if (method.getReturnType() != void.class) {
            throw new IllegalArgumentException(simpleName + " must return void");
        }
        if (method.getParameterCount() != 1 || method.getParameterTypes()[0] != ModGameTestHelper.class) {
            throw new IllegalArgumentException(simpleName + " must take 1 parameter of type ModGameTestHelper");
        }
        if (group == null) {
            throw new IllegalArgumentException(owner.getName() + " must be annotated with @GameTestGroup");
        }
    }

    private static Consumer<GameTestHelper> asConsumer(Method method) {
        return helper -> {
            try {
                method.invoke(null, helper);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException(e);
            }
        };
    }

    /**
     * Wraps the test body so the framework helper is replaced by a {@link ModGameTestHelper},
     * and records the test name on the structure block for later inspection.
     */
    public static Consumer<GameTestHelper> run(String fullName, @NotNull Consumer<GameTestHelper> helper) {
        return frameworkHelper -> {
            LesRaisinsArmor.LOGGER.info("Running GameTest {}", fullName);
            helper
                    .andThen(gameTestHelper -> {
                        StructureBlockEntity structureBlock = gameTestHelper.getBlockEntity(BlockPos.ZERO);
                        structureBlock.getPersistentData().putString("LesRaisinsArmorTestFunction", fullName);
                    })
                    .accept(ModGameTestHelper.of(frameworkHelper));
        };
    }
}
