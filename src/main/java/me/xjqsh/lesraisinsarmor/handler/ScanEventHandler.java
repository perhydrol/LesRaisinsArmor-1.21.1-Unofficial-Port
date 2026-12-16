package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.network.ServerScanOutput;
import me.xjqsh.lesraisinsarmor.scan.ScanFailure;
import me.xjqsh.lesraisinsarmor.scan.ScanService;
import me.xjqsh.lesraisinsarmor.util.ModProfiler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Server-thread lifecycle for active scan jobs. Jobs never survive a logout, death or dimension. */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class ScanEventHandler {
    private ScanEventHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        ModProfiler.SCAN_QUEUE.run(server.getProfiler(), server,
                runtime -> ScanService.tick(runtime, ServerScanOutput::new));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ScanService.cancel(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        // Scan jobs only exist for server players. Client-side and non-player deaths must never
        // touch the server job maps in an integrated server JVM.
        if (event.getEntity() instanceof ServerPlayer player) {
            ScanService.cancel(player, ScanFailure.DEATH, new ServerScanOutput(player));
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ScanService.cancel(player, ScanFailure.DIMENSION, new ServerScanOutput(player));
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ArmorSlots.EQUIPMENT.contains(event.getSlot())) {
            ScanService.cancel(player, ScanFailure.EQUIPMENT_CHANGED, new ServerScanOutput(player));
        }
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        // EntityLeaveLevelEvent also fires on the logical client for remote entities. The scan
        // jobs are server-thread state, so only real server players may trigger offline cleanup.
        if (event.getEntity() instanceof ServerPlayer player
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel) {
            ScanService.cancel(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            ScanService.cancelAllForReload(event.getPlayerList().getServer(), ServerScanOutput::new);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ScanService.cancelAll();
    }
}
