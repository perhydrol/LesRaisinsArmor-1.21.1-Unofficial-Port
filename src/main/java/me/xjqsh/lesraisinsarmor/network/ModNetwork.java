package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.scan.ScanService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Payload registration. The client-bound handler is a plain common hook; the actual client cache is
 * installed from a client-only setup class so dedicated servers never load Minecraft client types.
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
                        (payload, context) -> context.enqueueWork(() -> ScanClientHooks.handle(payload)));
    }
}
