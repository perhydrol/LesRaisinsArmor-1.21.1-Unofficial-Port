package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import me.xjqsh.lesraisinsarmor.network.ScanResultPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative IRS scan transactions. Requests carry no client data. Scans walk a loaded,
 * budgeted sphere on the server thread and are charged only at commit, after the center, dimension,
 * equipment, cooldown and durability are revalidated.
 *
 * <p>The client HUD and the server use {@link ScanAbility#first} for source selection. Structured
 * feedback is optional: clients without the feedback channel keep the original action-bar and
 * empty request/result protocol.</p>
 */
public final class ScanService {
    private static final int GLOBAL_BUDGET_PER_TICK = 4096;
    private static final int MAX_RESULTS = ScanResultPayload.MAX_RESULTS;
    private static final int MIN_REQUEST_INTERVAL = 10;
    private static final int JOB_TIMEOUT_TICKS = 600;

    private static final Map<UUID, Job> JOBS = new LinkedHashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST = new LinkedHashMap<>();
    private static long serverTick;
    private static int nextSession = 1;

    private ScanService() {
    }

    public static void request(ServerPlayer player) {
        if (player == null || player.level().isClientSide() || player.isSpectator() || !player.isAlive()) {
            return;
        }
        UUID id = player.getUUID();
        Long last = LAST_REQUEST.get(id);
        if (last != null && serverTick - last < MIN_REQUEST_INTERVAL) {
            return;
        }
        LAST_REQUEST.put(id, serverTick);
        if (!supportsResult(player)) {
            // Never charge a scan whose result channel cannot deliver the geometry.
            deny(player, ScanFeedbackPayload.Reason.INCOMPATIBLE);
            return;
        }
        if (!CommonConfig.enableActiveScan.get()) {
            deny(player, ScanFeedbackPayload.Reason.DISABLED);
            return;
        }
        if (JOBS.containsKey(id)) {
            deny(player, ScanFeedbackPayload.Reason.BUSY);
            return;
        }

        ScanAbility selection = select(player);
        if (selection == null) {
            deny(player, ScanFeedbackPayload.Reason.NO_ABILITY);
            return;
        }
        if (EffectStateService.isOnCooldown(player, selection.source())) {
            deny(player, ScanFeedbackPayload.Reason.COOLDOWN);
            return;
        }
        ItemStack costStack = player.getItemBySlot(selection.source().armorSlot().getSlot());
        if (!ScanAbility.hasDurability(player, costStack, selection.effect().durabilityCost())) {
            deny(player, ScanFeedbackPayload.Reason.DURABILITY);
            return;
        }

        int session = nextSession++;
        Job job = new Job(id, session, player.serverLevel().dimension(), player.blockPosition(),
                selection.source(), player.serverLevel().dimension().location(), costStack,
                BuiltInRegistries.ITEM.getKey(costStack.getItem()),
                Math.round(selection.effect().radius()), selection.effect().durationTicks(),
                selection.effect().cooldownTicks(), selection.effect().durabilityCost(), serverTick);
        JOBS.put(id, job);
        if (supportsFeedback(player)) {
            int wait = Math.max(1, JOB_TIMEOUT_TICKS - (int) (serverTick - job.startedTick));
            send(player, ScanFeedbackPayload.started(session, job.dimensionId, wait));
        }
    }

    public static void tick(MinecraftServer server) {
        serverTick++;
        if (JOBS.isEmpty()) {
            return;
        }
        int budget = GLOBAL_BUDGET_PER_TICK;
        List<Job> snapshot = new ArrayList<>(JOBS.values());
        int active = snapshot.size();
        if (active == 0) {
            return;
        }
        int share = Math.max(1, budget / active);
        for (Job job : snapshot) {
            if (budget <= 0) {
                break;
            }
            int use = Math.min(share, budget);
            budget -= use;
            process(server, job, use);
            if (job.done) {
                JOBS.remove(job.playerId);
            }
        }
    }

    /** Offline cleanup. No feedback can be delivered after logout or leaving the level. */
    public static void cancel(UUID playerId) {
        JOBS.remove(playerId);
        LAST_REQUEST.remove(playerId);
    }

    /** Online cancellation with a structured reason when the client supports feedback. */
    public static void cancel(ServerPlayer player, ScanFeedbackPayload.Reason reason) {
        if (player == null) {
            return;
        }
        Job job = JOBS.remove(player.getUUID());
        if (job != null && supportsFeedback(player)) {
            send(player, ScanFeedbackPayload.cancelled(job.session, reason));
        }
    }

    public static void cancelAll() {
        JOBS.clear();
        LAST_REQUEST.clear();
    }

    /** Datapack reload invalidates in-flight definitions, so online jobs end explicitly. */
    public static void cancelAllForReload(MinecraftServer server) {
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            cancel(player, ScanFeedbackPayload.Reason.INVALIDATED);
        }
        LAST_REQUEST.clear();
    }

    private static void process(MinecraftServer server, Job job, int budget) {
        ServerPlayer player = server.getPlayerList().getPlayer(job.playerId);
        if (player == null) {
            job.done = true;
            return;
        }
        if (!player.isAlive()) {
            fail(player, job, ScanFeedbackPayload.Reason.DEATH, false);
            return;
        }
        if (player.isSpectator()) {
            fail(player, job, ScanFeedbackPayload.Reason.CANCELLED, false);
            return;
        }
        if (!player.serverLevel().dimension().equals(job.dimension)) {
            fail(player, job, ScanFeedbackPayload.Reason.DIMENSION, false);
            return;
        }
        if (player.blockPosition().distSqr(job.center) > 4.0D) {
            fail(player, job, ScanFeedbackPayload.Reason.CANCELLED, false);
            return;
        }
        if (serverTick - job.startedTick > JOB_TIMEOUT_TICKS) {
            fail(player, job, ScanFeedbackPayload.Reason.TIMEOUT, false);
            return;
        }
        ServerLevel level = player.serverLevel();
        int total = job.volume.total();
        int processed = 0;
        while (job.cursor < total && processed < budget) {
            int index = job.cursor++;
            processed++;
            if (!job.volume.inside(index)) {
                continue;
            }
            BlockPos pos = job.volume.offset(index, job.center);
            if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()
                    || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModTags.ORES) || state.is(ModTags.ORE_SCAN_BLACKLIST)) {
                continue;
            }
            job.ores.offer(pos);
        }
        if (job.cursor >= total) {
            finish(player, job);
            job.done = true;
        }
    }

    private static void finish(ServerPlayer player, Job job) {
        if (!supportsResult(player)) {
            fail(player, job, ScanFeedbackPayload.Reason.INCOMPATIBLE, false);
            return;
        }
        ScanAbility current = select(player);
        if (current == null || !current.source().equals(job.source)
                || !sameScan(current.effect(), job)
                || EffectStateService.isOnCooldown(player, job.source)) {
            fail(player, job, ScanFeedbackPayload.Reason.INVALIDATED, true);
            return;
        }
        ItemStack costStack = player.getItemBySlot(job.source.armorSlot().getSlot());
        if (!job.sourceItemId.equals(BuiltInRegistries.ITEM.getKey(costStack.getItem()))
                || !ItemStack.isSameItemSameComponents(costStack, job.sourceSnapshot)) {
            fail(player, job, ScanFeedbackPayload.Reason.INVALIDATED, true);
            return;
        }
        if (!ScanAbility.hasDurability(player, costStack, job.durabilityCost)) {
            fail(player, job, ScanFeedbackPayload.Reason.DURABILITY, true);
            return;
        }
        boolean free = player.getAbilities().instabuild
                || costStack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE);
        int before = costStack.getDamageValue();
        if (!free) {
            costStack.setDamageValue(before + job.durabilityCost);
        }
        if (!EffectStateService.setCooldown(player, job.source, job.cooldownTicks)) {
            if (!free) {
                costStack.setDamageValue(before);
            }
            fail(player, job, ScanFeedbackPayload.Reason.STATE_FAILED, true);
            return;
        }

        List<BlockPos> selected = job.ores.sorted();
        List<Integer> packed = new ArrayList<>(Math.min(MAX_RESULTS, selected.size()));
        for (int i = 0; i < selected.size() && i < MAX_RESULTS; i++) {
            packed.add(ScanResultPayload.pack(job.center, selected.get(i)));
        }
        ScanResultPayload payload = new ScanResultPayload(job.session, job.dimensionId, job.center,
                job.durationTicks, packed);
        PacketDistributor.sendToPlayer(player, payload);
        if (selected.isEmpty() && !supportsFeedback(player)) {
            player.displayClientMessage(Component.translatable("lrarmor.scan.empty")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static void fail(ServerPlayer player, Job job, ScanFeedbackPayload.Reason reason,
            boolean notifyOldClients) {
        job.done = true;
        if (supportsFeedback(player)) {
            send(player, ScanFeedbackPayload.cancelled(job.session, reason));
        } else if (notifyOldClients) {
            player.displayClientMessage(Component.translatable(oldClientKey(reason))
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static boolean sameScan(ResolvedEffect.Scan scan, Job job) {
        return scan.radius() == job.radius
                && scan.durationTicks() == job.durationTicks
                && scan.cooldownTicks() == job.cooldownTicks
                && scan.durabilityCost() == job.durabilityCost;
    }

    /**
     * The first resolved scan contribution in stable key order. This is the only source-selection
     * rule; the HUD, request validation and commit all call it.
     */
    private static ScanAbility select(ServerPlayer player) {
        List<EffectContribution> contributions = EquipmentService.resolve(player).contributions();
        return ScanAbility.first(contributions);
    }

    private static boolean supportsResult(ServerPlayer player) {
        return player.connection.hasChannel(ScanResultPayload.TYPE);
    }

    private static boolean supportsFeedback(ServerPlayer player) {
        return player.connection.hasChannel(ScanFeedbackPayload.TYPE);
    }

    private static void deny(ServerPlayer player, ScanFeedbackPayload.Reason reason) {
        if (supportsFeedback(player)) {
            send(player, ScanFeedbackPayload.denied(reason));
        } else {
            player.displayClientMessage(Component.translatable(oldClientKey(reason))
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    /** H2a clients only know the original action-bar keys. */
    private static String oldClientKey(ScanFeedbackPayload.Reason reason) {
        return switch (reason) {
            case NO_ABILITY -> "lrarmor.scan.no_helmet";
            case STATE_FAILED, TIMEOUT, CANCELLED, DIMENSION, DEATH, EQUIPMENT_CHANGED ->
                    "lrarmor.scan.invalidated";
            default -> reason.translationKey();
        };
    }

    private static void send(ServerPlayer player, ScanFeedbackPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    private static final class Job {
        private final UUID playerId;
        private final int session;
        private final ResourceKey<Level> dimension;
        private final BlockPos center;
        private final EffectSource source;
        private final ResourceLocation dimensionId;
        private final ItemStack sourceSnapshot;
        private final ResourceLocation sourceItemId;
        private final int radius;
        private final ScanVolume volume;
        private final NearestOres ores;
        private final int durationTicks;
        private final int cooldownTicks;
        private final int durabilityCost;
        private final long startedTick;
        private int cursor;
        private boolean done;

        private Job(UUID playerId, int session, ResourceKey<Level> dimension, BlockPos center,
                EffectSource source, ResourceLocation dimensionId, ItemStack sourceStack,
                ResourceLocation sourceItemId, int radius, int durationTicks, int cooldownTicks,
                int durabilityCost, long startedTick) {
            this.playerId = playerId;
            this.session = session;
            this.dimension = dimension;
            this.center = center;
            this.source = source;
            this.dimensionId = dimensionId;
            this.sourceSnapshot = sourceStack.copy();
            this.sourceItemId = sourceItemId;
            this.radius = radius;
            this.volume = new ScanVolume(radius);
            this.ores = new NearestOres(center, MAX_RESULTS);
            this.durationTicks = durationTicks;
            this.cooldownTicks = cooldownTicks;
            this.durabilityCost = durabilityCost;
            this.startedTick = startedTick;
        }
    }
}
