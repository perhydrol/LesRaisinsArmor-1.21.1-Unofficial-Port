package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.scan.ScanService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Payload registration. Client-bound handlers are plain common hooks; the actual client caches are
 * installed from a client-only setup class so dedicated servers never load client types.
 *
 * <p>The request and result payloads keep their original version 1 wire format. Feedback and
 * effective-config messages are additional optional channels, so old peers still work through the
 * action-bar fallback.</p>
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .optional()
                .playToServer(ScanRequestPayload.TYPE, ScanRequestPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                ScanService.request(player);
                            }
                        }))
                .playToClient(ScanResultPayload.TYPE, ScanResultPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> ScanClientHooks.handle(payload)))
                .playToClient(ScanFeedbackPayload.TYPE, ScanFeedbackPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> ScanClientHooks.handleFeedback(payload)))
                .playToClient(AbilityConfigPayload.TYPE, AbilityConfigPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> ScanClientHooks.handleConfig(payload)));
    }

    public static void sendAbilityConfig(ServerPlayer player) {
        if (player == null || !player.connection.hasChannel(AbilityConfigPayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToPlayer(player, abilityConfig());
    }

    public static void broadcastAbilityConfig(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendAbilityConfig(player);
        }
    }

    private static AbilityConfigPayload abilityConfig() {
        return new AbilityConfigPayload(CommonConfig.enableArmorAttribute.get(),
                CommonConfig.enableArmorSetEffect.get(), CommonConfig.enableActiveScan.get());
    }

    @SubscribeEvent
    public static void onCommonConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getType() != ModConfig.Type.COMMON) {
            return;
        }
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        // Config reloads are not guaranteed to run on the server thread. Packet sends and the
        // static scan-job maps are server-thread owned, so hop before touching either.
        server.execute(() -> {
            broadcastAbilityConfig(server);
            if (!CommonConfig.enableActiveScan.get()) {
                ScanService.cancelAllForReload(server);
            }
        });
    }
}
