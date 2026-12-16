package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.handler.EquipmentLifecycle;
import me.xjqsh.lesraisinsarmor.scan.ScanService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Payload registration. Client-bound handlers are plain common hooks; the actual client caches are
 * installed from a client-only setup class so dedicated servers never load client types.
 *
 * <p>The request and result payloads keep their original version 1 wire format. Feedback and
 * effective-config messages are additional optional channels, so old peers still work through the
 * action-bar fallback.</p>
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class ModNetwork {
    @Nullable
    private static AbilityConfigPayload lastAbilityConfig;

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .optional()
                .playToServer(ScanRequestPayload.TYPE, ScanRequestPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                ScanService.request(player, new ServerScanOutput(player));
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

    record ConfigApplyPlan(boolean effectRules, boolean attributeRules, boolean scanRules) {
        static final ConfigApplyPlan NONE = new ConfigApplyPlan(false, false, false);

        boolean unchanged() {
            return !effectRules && !scanRules;
        }
    }

    static ConfigApplyPlan planConfigChange(@Nullable AbilityConfigPayload previous,
            AbilityConfigPayload next) {
        if (next.equals(previous)) {
            return ConfigApplyPlan.NONE;
        }
        boolean attributeRules = previous == null
                || previous.attributeEffects() != next.attributeEffects();
        boolean effectRules = attributeRules || previous == null
                || previous.suitEffects() != next.suitEffects();
        boolean scanRules = previous == null || previous.activeScan() != next.activeScan();
        return new ConfigApplyPlan(effectRules, attributeRules, scanRules);
    }

    @SubscribeEvent
    public static void onCommonConfigLoading(ModConfigEvent.Loading event) {
        if (isModCommonConfig(event.getConfig())) {
            lastAbilityConfig = abilityConfig();
        }
    }

    @SubscribeEvent
    public static void onCommonConfigReload(ModConfigEvent.Reloading event) {
        if (!isModCommonConfig(event.getConfig())) {
            return;
        }
        AbilityConfigPayload next = abilityConfig();
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            lastAbilityConfig = next;
            return;
        }
        // Config reloads are not guaranteed to run on the server thread. Packet sends and the
        // static scan-job maps are server-thread owned, so hop before touching either.
        server.execute(() -> applyCommonConfig(server, next));
    }

    private static void applyCommonConfig(MinecraftServer server, AbilityConfigPayload next) {
        AbilityConfigPayload previous = lastAbilityConfig;
        lastAbilityConfig = next;
        ConfigApplyPlan plan = planConfigChange(previous, next);
        if (plan.unchanged()) {
            return;
        }
        if (plan.effectRules()) {
            EquipmentLifecycle.refreshAfterRuleChange(server, plan.attributeRules());
        }
        broadcastAbilityConfig(server);
        if (plan.scanRules() && !next.activeScan()) {
            ScanService.cancelAllForReload(server, ServerScanOutput::new);
        }
    }

    private static boolean isModCommonConfig(ModConfig config) {
        return config.getType() == ModConfig.Type.COMMON
                && LesRaisinsArmor.MOD_ID.equals(config.getModId());
    }
}
