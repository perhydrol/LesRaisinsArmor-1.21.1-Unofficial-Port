package me.xjqsh.lesraisinsarmor.network;

import java.util.function.Consumer;

/**
 * Common indirection for the client-only scan caches. Kept free of Minecraft client imports so the
 * dedicated server can load the payload registration without touching client classes.
 */
public final class ScanClientHooks {
    private static Consumer<ScanResultPayload> resultHandler = payload -> {
    };
    private static Consumer<ScanFeedbackPayload> feedbackHandler = payload -> {
    };
    private static Consumer<AbilityConfigPayload> configHandler = payload -> {
    };

    private ScanClientHooks() {
    }

    public static void installResult(Consumer<ScanResultPayload> clientHandler) {
        resultHandler = clientHandler == null ? payload -> {
        } : clientHandler;
    }

    public static void installFeedback(Consumer<ScanFeedbackPayload> clientHandler) {
        feedbackHandler = clientHandler == null ? payload -> {
        } : clientHandler;
    }

    public static void installConfig(Consumer<AbilityConfigPayload> clientHandler) {
        configHandler = clientHandler == null ? payload -> {
        } : clientHandler;
    }

    /** Kept for the original single-handler setup path. */
    public static void install(Consumer<ScanResultPayload> clientHandler) {
        installResult(clientHandler);
    }

    public static void handle(ScanResultPayload payload) {
        resultHandler.accept(payload);
    }

    public static void handleFeedback(ScanFeedbackPayload payload) {
        feedbackHandler.accept(payload);
    }

    public static void handleConfig(AbilityConfigPayload payload) {
        configHandler.accept(payload);
    }
}
