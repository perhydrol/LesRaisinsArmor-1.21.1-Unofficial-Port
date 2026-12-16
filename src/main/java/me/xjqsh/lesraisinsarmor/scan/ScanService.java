package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Server-authoritative IRS scan transactions. Requests carry no client data. Scans walk a loaded,
 * budgeted sphere on the server thread and are charged only at commit, after the center, dimension,
 * equipment, cooldown, durability and result encodability are revalidated.
 *
 * <p>The client HUD and the server use {@link ScanAbility#first} for source selection. Structured
 * feedback and result packets are produced by an injected {@link ScanOutput}; business code never
 * imports payloads or sends packets itself. Clients without the feedback channel keep the original
 * action-bar and empty request/result protocol through the network adapter.</p>
 */
public final class ScanService {
    private static final int GLOBAL_BUDGET_PER_TICK = 4096;
    private static final int MAX_RESULTS = ScanResult.MAX_POSITIONS;
    private static final int MIN_REQUEST_INTERVAL = 10;
    private static final int JOB_TIMEOUT_TICKS = 600;

    private static final Map<UUID, Job> JOBS = new LinkedHashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST = new LinkedHashMap<>();
    private static long serverTick;
    private static int nextSession = 1;

    private ScanService() {
    }

    public static void request(ServerPlayer player, ScanOutput output) {
        if (player == null || player.level().isClientSide() || player.isSpectator() || !player.isAlive()) {
            return;
        }
        UUID id = player.getUUID();
        Long last = LAST_REQUEST.get(id);
        if (last != null && serverTick - last < MIN_REQUEST_INTERVAL) {
            return;
        }
        LAST_REQUEST.put(id, serverTick);
        if (!output.canReceiveResult()) {
            // Never charge a scan whose result channel cannot deliver the geometry.
            output.rejected(ScanFailure.INCOMPATIBLE);
            return;
        }
        if (!CommonConfig.enableActiveScan.get()) {
            output.rejected(ScanFailure.DISABLED);
            return;
        }
        if (JOBS.containsKey(id)) {
            output.rejected(ScanFailure.BUSY);
            return;
        }

        ScanAbility selection = select(player);
        if (selection == null) {
            output.rejected(ScanFailure.NO_ABILITY);
            return;
        }
        if (EffectStateService.isOnCooldown(player, selection.source())) {
            output.rejected(ScanFailure.COOLDOWN);
            return;
        }
        ItemStack costStack = player.getItemBySlot(selection.source().armorSlot().getSlot());
        if (!ScanAbility.hasDurability(player, costStack, selection.effect().durabilityCost())) {
            output.rejected(ScanFailure.DURABILITY);
            return;
        }

        int session = nextSession++;
        ScanJobParams params = ScanJobParams.from(selection.effect());
        Job job = new Job(id, session, player.serverLevel().dimension(), player.blockPosition(),
                selection.source(), player.serverLevel().dimension().location(), costStack,
                BuiltInRegistries.ITEM.getKey(costStack.getItem()), params, serverTick);
        JOBS.put(id, job);
        if (output.canReceiveFeedback()) {
            int wait = Math.max(1, JOB_TIMEOUT_TICKS - (int) (serverTick - job.startedTick));
            output.accepted(session, job.dimensionId, wait);
        }
    }

    public static void tick(MinecraftServer server, Function<ServerPlayer, ScanOutput> outputs) {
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
            process(server, job, use, outputs);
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
    public static void cancel(ServerPlayer player, ScanFailure reason, ScanOutput output) {
        if (player == null) {
            return;
        }
        Job job = JOBS.remove(player.getUUID());
        if (job != null) {
            output.cancelled(job.session, reason, false);
        }
    }

    public static void cancelAll() {
        JOBS.clear();
        LAST_REQUEST.clear();
    }

    /** Datapack reload invalidates in-flight definitions, so online jobs end explicitly. */
    public static void cancelAllForReload(MinecraftServer server,
            Function<ServerPlayer, ScanOutput> outputs) {
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            cancel(player, ScanFailure.INVALIDATED, outputs.apply(player));
        }
        LAST_REQUEST.clear();
    }

    private static void process(MinecraftServer server, Job job, int budget,
            Function<ServerPlayer, ScanOutput> outputs) {
        ServerPlayer player = server.getPlayerList().getPlayer(job.playerId);
        if (player == null) {
            job.done = true;
            return;
        }
        ScanOutput output = outputs.apply(player);
        if (!player.isAlive()) {
            fail(job, ScanFailure.DEATH, false, output);
            return;
        }
        if (player.isSpectator()) {
            fail(job, ScanFailure.CANCELLED, false, output);
            return;
        }
        if (!player.serverLevel().dimension().equals(job.dimension)) {
            fail(job, ScanFailure.DIMENSION, false, output);
            return;
        }
        if (player.blockPosition().distSqr(job.center) > 4.0D) {
            fail(job, ScanFailure.CANCELLED, false, output);
            return;
        }
        if (serverTick - job.startedTick > JOB_TIMEOUT_TICKS) {
            fail(job, ScanFailure.TIMEOUT, false, output);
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
            finish(player, job, output);
            job.done = true;
        }
    }

    private static void finish(ServerPlayer player, Job job, ScanOutput output) {
        if (!output.canReceiveResult()) {
            fail(job, ScanFailure.INCOMPATIBLE, false, output);
            return;
        }
        ScanAbility current = select(player);
        if (current == null || !current.source().equals(job.source)
                || !sameScan(current.effect(), job)
                || EffectStateService.isOnCooldown(player, job.source)) {
            fail(job, ScanFailure.INVALIDATED, true, output);
            return;
        }
        ItemStack costStack = player.getItemBySlot(job.source.armorSlot().getSlot());
        if (!job.sourceItemId.equals(BuiltInRegistries.ITEM.getKey(costStack.getItem()))
                || !ItemStack.isSameItemSameComponents(costStack, job.sourceSnapshot)) {
            fail(job, ScanFailure.INVALIDATED, true, output);
            return;
        }
        if (!ScanAbility.hasDurability(player, costStack, job.params.durabilityCost())) {
            fail(job, ScanFailure.DURABILITY, true, output);
            return;
        }
        List<BlockPos> selected = job.ores.sorted();
        ScanResult result = new ScanResult(job.session, job.dimensionId, job.center,
                job.params.durationTicks(), selected);
        ScanOutput.Prepared prepared = output.prepare(result);
        if (prepared == null) {
            fail(job, ScanFailure.RESULT_UNAVAILABLE, true, output);
            return;
        }

        boolean free = player.getAbilities().instabuild
                || costStack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE);
        int before = costStack.getDamageValue();
        if (!free) {
            costStack.setDamageValue(before + job.params.durabilityCost());
        }
        if (!EffectStateService.setCooldown(player, job.source, job.params.cooldownTicks())) {
            if (!free) {
                costStack.setDamageValue(before);
            }
            fail(job, ScanFailure.STATE_FAILED, true, output);
            return;
        }

        output.succeeded(prepared, result.positions().isEmpty());
    }

    private static void fail(Job job, ScanFailure reason, boolean notifyOldClients, ScanOutput output) {
        job.done = true;
        output.cancelled(job.session, reason, notifyOldClients);
    }

    private static boolean sameScan(ResolvedEffect.Scan scan, Job job) {
        return job.params.matches(scan);
    }

    /**
     * The first resolved scan contribution in stable key order. This is the only source-selection
     * rule; the HUD, request validation and commit all call it.
     */
    private static ScanAbility select(ServerPlayer player) {
        List<EffectContribution> contributions = EquipmentService.resolve(player).contributions();
        return ScanAbility.first(contributions);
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
        private final ScanJobParams params;
        private final ScanVolume volume;
        private final NearestOres ores;
        private final long startedTick;
        private int cursor;
        private boolean done;

        private Job(UUID playerId, int session, ResourceKey<Level> dimension, BlockPos center,
                EffectSource source, ResourceLocation dimensionId, ItemStack sourceStack,
                ResourceLocation sourceItemId, ScanJobParams params, long startedTick) {
            this.playerId = playerId;
            this.session = session;
            this.dimension = dimension;
            this.center = center;
            this.source = source;
            this.dimensionId = dimensionId;
            this.sourceSnapshot = sourceStack.copy();
            this.sourceItemId = sourceItemId;
            this.params = params;
            this.volume = new ScanVolume(params.volumeRadius());
            this.ores = new NearestOres(center, MAX_RESULTS);
            this.startedTick = startedTick;
        }
    }
}
