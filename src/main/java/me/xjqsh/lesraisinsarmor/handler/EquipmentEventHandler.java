package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.WearerTags;
import me.xjqsh.lesraisinsarmor.effect.VisibilityTracker;
import me.xjqsh.lesraisinsarmor.util.ModProfiler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Event adapter for equipment refresh triggers. The staggered 10-tick entity check is the normal
 * path for every tagged living entity; login, respawn, dimension changes, commands and datapack
 * reloads explicitly call the same idempotent service. Equipment-change events only invalidate the
 * derived ability cache; they intentionally do not run a full recompute.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class EquipmentEventHandler {
    private static final int REFRESH_INTERVAL_TICKS = 10;

    private EquipmentEventHandler() {
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        if (!WearerTags.isWearer(living)) {
            return;
        }
        var profiler = living.level().getProfiler();
        ModProfiler.VISIBILITY.run(profiler, living, VisibilityTracker::tick);
        if ((living.tickCount + living.getId()) % REFRESH_INTERVAL_TICKS == 0) {
            ModProfiler.EQUIPMENT_REFRESH.run(profiler, living, EquipmentService::refresh);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EquipmentService.refresh(player);
            me.xjqsh.lesraisinsarmor.network.ModNetwork.sendAbilityConfig(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EquipmentService.refresh(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EquipmentService.refresh(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        EquipmentService.clear(event.getOriginal());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        EquipmentService.clear(player);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        AbilityCache.clear(event.getEntity());
        VisibilityTracker.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        AbilityCache.clear(event.getEntity());
        VisibilityTracker.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity living) {
            EquipmentService.clear(living);
        }
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living
                && WearerTags.isWearer(living)) {
            EquipmentService.refresh(living);
        }
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            EquipmentService.reloadAll(server);
            me.xjqsh.lesraisinsarmor.network.ModNetwork.broadcastAbilityConfig(server);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        EquipmentService.clearAll();
    }
}
