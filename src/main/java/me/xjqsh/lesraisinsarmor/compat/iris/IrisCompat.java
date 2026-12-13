package me.xjqsh.lesraisinsarmor.compat.iris;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.neoforged.fml.ModList;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Optional Iris bridge. No Iris type is referenced from this class and the nested holder is only
 * initialized after the Iris mod is detected, so the bridge cannot be loaded on a client without
 * Iris (or on a dedicated server).
 *
 * <p>Only stable Iris API v0 methods are used through reflection:
 * {@code isShaderPackInUse()} and {@code isRenderingShadowPass()}. Rendering decisions are made by
 * the caller; this class never touches Iris pipelines, shaders or framebuffers.</p>
 */
public final class IrisCompat {
    public static final String MOD_ID = "iris";
    private static final String API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";

    private IrisCompat() {
    }

    public static boolean isAvailable() {
        return Access.instance() != null;
    }

    public static boolean isShaderPackInUse() {
        Access access = Access.instance();
        return access != null && access.shaderPackInUse();
    }

    public static boolean isRenderingShadowPass() {
        Access access = Access.instance();
        return access != null && access.shadowPass();
    }

    private static boolean modLoaded() {
        try {
            return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
        } catch (RuntimeException | LinkageError error) {
            return false;
        }
    }

    /**
     * Lazily resolves the API exactly once. On a client without Iris the reflective lookup is
     * skipped before {@code Class.forName} is reached, so no Iris API class is resolved.
     */
    private static final class Access {
        private static volatile boolean resolved;
        private static volatile Access instance;

        private final Object api;
        private final Method shaderPackInUse;
        private final Method shadowPass;

        private Access(Object api, Method shaderPackInUse, Method shadowPass) {
            this.api = api;
            this.shaderPackInUse = shaderPackInUse;
            this.shadowPass = shadowPass;
        }

        private static Access instance() {
            if (!resolved) {
                resolve();
            }
            return instance;
        }

        private static synchronized void resolve() {
            if (resolved) {
                return;
            }
            resolved = true;
            if (!modLoaded()) {
                return;
            }
            try {
                Class<?> apiClass = Class.forName(API_CLASS, false,
                        IrisCompat.class.getClassLoader());
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Method shaderPackInUse = apiClass.getMethod("isShaderPackInUse");
                Method shadowPass = apiClass.getMethod("isRenderingShadowPass");
                instance = new Access(api, shaderPackInUse, shadowPass);
                LesRaisinsArmor.LOGGER.info("Iris compatibility enabled through public API");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LesRaisinsArmor.LOGGER.warn("Iris is present but its public API is unavailable", error);
            }
        }

        private boolean shaderPackInUse() {
            return invoke(this.shaderPackInUse);
        }

        private boolean shadowPass() {
            return invoke(this.shadowPass);
        }

        private boolean invoke(Method method) {
            try {
                return (boolean) method.invoke(this.api);
            } catch (IllegalAccessException | InvocationTargetException | RuntimeException error) {
                return false;
            }
        }
    }

}
