package me.xjqsh.lesraisinsarmor.network;

import java.util.function.Consumer;

/**
 * Common indirection for the client-only scan result cache. Kept free of Minecraft client imports
 * so the dedicated server can load the payload registration without touching client classes.
 */
public final class ScanClientHooks {
    private static Consumer<ScanResultPayload> handler = payload -> {
    };

    private ScanClientHooks() {
    }

    public static void install(Consumer<ScanResultPayload> clientHandler) {
        handler = clientHandler == null ? payload -> {
        } : clientHandler;
    }

    public static void handle(ScanResultPayload payload) {
        handler.accept(payload);
    }
}
