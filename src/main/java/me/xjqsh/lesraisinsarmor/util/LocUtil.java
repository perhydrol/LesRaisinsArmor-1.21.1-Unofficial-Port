package me.xjqsh.lesraisinsarmor.util;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class LocUtil {
    private static final String EXTENSION = ".json";

    @Nullable
    public static ResourceLocation fromFile(ResourceLocation file, String directory) {
        String path = stripDirectoryAndExtension(file.getPath(), directory);
        return path == null ? null : ResourceLocation.tryBuild(file.getNamespace(), path);
    }

    /**
     * Strips only the given leading directory segment and a trailing {@code .json} extension.
     *
     * @return the remaining path, or {@code null} when the path is not inside the given directory
     */
    @Nullable
    static String stripDirectoryAndExtension(String path, String directory) {
        String prefix = directory.endsWith("/") ? directory : directory + "/";
        if (!path.startsWith(prefix)) {
            return null;
        }
        String stripped = path.substring(prefix.length());
        if (stripped.endsWith(EXTENSION)) {
            stripped = stripped.substring(0, stripped.length() - EXTENSION.length());
        }
        return stripped;
    }
}
