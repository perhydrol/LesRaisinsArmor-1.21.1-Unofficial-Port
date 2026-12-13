package me.xjqsh.lesraisinsarmor.client.profile;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Resolves the report directory and performs the single asynchronous write. No game object is
 * touched on the worker thread.
 */
final class ProfileReporter {
    private static final String DIRECTORY = "lrarmor-profiles";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final AtomicInteger SERIAL = new AtomicInteger();

    private ProfileReporter() {
    }

    static Map<String, String> environment() {
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("minecraft", SharedConstants.getCurrentVersion().getName());
        putModVersion(environment, "neoforge", "neoforge");
        putModVersion(environment, "geckolib", "geckolib");
        putModVersion(environment, "epicfight", "epicfight");
        putModVersion(environment, "iris", "iris");
        putModVersion(environment, "sodium", "sodium");
        environment.putIfAbsent("epicfight", "absent");
        environment.putIfAbsent("iris", "absent");
        environment.putIfAbsent("sodium", "absent");
        environment.put("java", System.getProperty("java.version", "unknown"));
        return environment;
    }

    static void submit(ProfileReport report) {
        String name = FILE_TIME.format(LocalDateTime.now()) + "-" + report.mode() + "-"
                + Integer.toHexString(SERIAL.incrementAndGet() & 0xFFFF);
        Path directory = Minecraft.getInstance().gameDirectory.toPath().resolve(DIRECTORY)
                .resolve(name);
        String relative = DIRECTORY + "/" + name + "/summary.json";

        CompletableFuture.supplyAsync(() -> report.writeTo(directory))
                .whenComplete((success, error) -> Minecraft.getInstance().execute(() -> {
                    RenderProfiler.completeWrite();
                    if (error != null || !Boolean.TRUE.equals(success)) {
                        LesRaisinsArmor.LOGGER.warn("Failed to write render profile report to {}",
                                directory, error);
                        notifyPlayer(Component.translatable("command.lrarmor.profile.failed",
                                directory.toString()));
                    } else {
                        LesRaisinsArmor.LOGGER.info("Render profile report written to {}",
                                directory.toAbsolutePath());
                        notifyPlayer(Component.translatable("command.lrarmor.profile.written",
                                relative));
                    }
                }));
    }

    private static void putModVersion(Map<String, String> environment, String key, String modId) {
        ModList.get().getModContainerById(modId)
                .ifPresent(container -> environment.put(key,
                        container.getModInfo().getVersion().toString()));
    }

    private static void notifyPlayer(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(message, false);
        } else {
            LesRaisinsArmor.LOGGER.info(message.getString());
        }
    }
}
