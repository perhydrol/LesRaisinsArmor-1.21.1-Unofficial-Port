package me.xjqsh.lesraisinsarmor.client.profile;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Client command and lifecycle glue for the profiler. It contains no rendering logic.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, value = Dist.CLIENT)
public final class ProfileClientEvents {
    private static final int AUTO_PROFILE_SECONDS = 120;
    private static boolean autoProfileStarted;

    private ProfileClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lrarprofile")
                .then(Commands.literal("start")
                        .then(Commands.literal("frame")
                                .then(Commands.argument("seconds",
                                                IntegerArgumentType.integer(RenderProfiler.MIN_SECONDS,
                                                        RenderProfiler.MAX_SECONDS))
                                        .executes(context -> start(context,
                                                ProfileSession.Mode.FRAME))))
                        .then(Commands.literal("detail")
                                .then(Commands.argument("seconds",
                                                IntegerArgumentType.integer(RenderProfiler.MIN_SECONDS,
                                                        RenderProfiler.MAX_SECONDS))
                                        .executes(context -> start(context,
                                                ProfileSession.Mode.DETAIL))))
                        .then(Commands.literal("cold")
                                .then(Commands.argument("seconds",
                                                IntegerArgumentType.integer(RenderProfiler.MIN_SECONDS,
                                                        RenderProfiler.MAX_SECONDS))
                                        .executes(context -> start(context,
                                                ProfileSession.Mode.COLD)))))
                .then(Commands.literal("status").executes(ProfileClientEvents::status))
                .then(Commands.literal("stop").executes(ProfileClientEvents::stop))
                .then(Commands.literal("cancel").executes(ProfileClientEvents::cancel)));
    }

    @SubscribeEvent
    public static void onFramePre(RenderFrameEvent.Pre event) {
        RenderProfiler.onFramePre();
    }

    @SubscribeEvent
    public static void onFramePost(RenderFrameEvent.Post event) {
        RenderProfiler.onFramePost();
    }

    /**
     * Starts one bounded detail session per client process. The release is intended for in-modpack
     * testing, so collection is on by default; {@code -Dlrarmor.profile.auto=false} disables it.
     */
    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        if (autoProfileStarted) {
            return;
        }
        autoProfileStarted = true;
        if (!Boolean.parseBoolean(System.getProperty("lrarmor.profile.auto", "true"))) {
            return;
        }
        RenderProfiler.StartResult result = RenderProfiler.start(ProfileSession.Mode.DETAIL,
                AUTO_PROFILE_SECONDS);
        if (result == RenderProfiler.StartResult.STARTED) {
            LesRaisinsArmor.LOGGER.info("Started automatic {}-second detail render profile",
                    AUTO_PROFILE_SECONDS);
        } else {
            LesRaisinsArmor.LOGGER.info("Automatic render profile was not started: {}", result);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RenderProfiler.onDisconnect();
    }

    private static int start(CommandContext<CommandSourceStack> context,
            ProfileSession.Mode mode) {
        int seconds = IntegerArgumentType.getInteger(context, "seconds");
        RenderProfiler.StartResult result = RenderProfiler.start(mode, seconds);
        Component message = switch (result) {
            case STARTED -> Component.translatable("command.lrarmor.profile.started", mode.id(),
                    seconds, mode == ProfileSession.Mode.COLD ? 0 : RenderProfiler.WARMUP_SECONDS);
            case BUSY -> Component.translatable("command.lrarmor.profile.busy");
            case WRITING -> Component.translatable("command.lrarmor.profile.writing");
            case INVALID_DURATION -> Component.translatable("command.lrarmor.profile.invalid_duration",
                    RenderProfiler.MIN_SECONDS, RenderProfiler.MAX_SECONDS);
        };
        return respond(context.getSource(), message, result == RenderProfiler.StartResult.STARTED);
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        RenderProfiler.Status status = RenderProfiler.status();
        Component message = switch (status.phase()) {
            case "off" -> Component.translatable("command.lrarmor.profile.status.off");
            case "writing" -> Component.translatable("command.lrarmor.profile.status.writing");
            default -> Component.translatable("command.lrarmor.profile.status.active",
                    status.phase(), status.mode(), formatSeconds(status.remainingMillis()),
                    status.frames(), status.failures());
        };
        return respond(context.getSource(), message, true);
    }

    private static int stop(CommandContext<CommandSourceStack> context) {
        boolean stopped = RenderProfiler.stop();
        Component message = stopped ? Component.translatable("command.lrarmor.profile.stop")
                : Component.translatable("command.lrarmor.profile.no_session");
        return respond(context.getSource(), message, stopped);
    }

    private static int cancel(CommandContext<CommandSourceStack> context) {
        boolean cancelled = RenderProfiler.cancel();
        Component message = cancelled ? Component.translatable("command.lrarmor.profile.cancel")
                : Component.translatable("command.lrarmor.profile.no_session");
        return respond(context.getSource(), message, cancelled);
    }

    private static int respond(CommandSourceStack source, Component message, boolean success) {
        if (success) {
            source.sendSuccess(() -> message, false);
            return 1;
        }
        source.sendFailure(message);
        return 0;
    }

    private static String formatSeconds(long millis) {
        return String.format(java.util.Locale.ROOT, "%.1f", millis / 1000.0);
    }

    /**
     * A reload invalidates the current comparison window. Registration belongs to client setup.
     */
    public static final class ReloadListener implements ResourceManagerReloadListener {
        @Override
        public void onResourceManagerReload(@NotNull ResourceManager resourceManager) {
            RenderProfiler.onResourceReload();
        }
    }
}
