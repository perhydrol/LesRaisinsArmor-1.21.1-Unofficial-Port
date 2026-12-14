package me.xjqsh.lesraisinsarmor.gametest;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Moves the structure directory and namespace from every test method to the declaring class,
 * so test methods only need to name the template file.
 *
 * <p>Copied from Create's GameTest wrapper (MIT) and adapted to this mod.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface GameTestGroup {
    /**
     * Subdirectory of {@code data/<namespace>/structure/gametest} holding this group's templates.
     */
    String path();

    /**
     * Namespace the templates are loaded from.
     */
    String namespace() default LesRaisinsArmor.MOD_ID;
}
