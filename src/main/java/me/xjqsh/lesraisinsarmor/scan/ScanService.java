package me.xjqsh.lesraisinsarmor.scan;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ModTags;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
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
        if (!CommonConfig.enableActiveScan.get()) {
            deny(player, "lrarmor.scan.disabled");
            return;
        }
        UUID id = player.getUUID();
        Long last = LAST_REQUEST.get(id);
        if (last != null && serverTick - last < MIN_REQUEST_INTERVAL) {
            return;
        }
        LAST_REQUEST.put(id, serverTick);
        if (JOBS.containsKey(id)) {
            deny(player, "lrarmor.scan.busy");
            return;
        }

        ScanSelection selection = select(player);
        if (selection == null) {
            deny(player, "lrarmor.scan.no_helmet");
            return;
        }
        if (EffectStateService.isOnCooldown(player, selection.source())) {
            deny(player, "lrarmor.scan.cooldown");
            return;
        }
        ItemStack costStack = player.getItemBySlot(selection.source().armorSlot().getSlot());
        if (!hasDurability(costStack, selection.scan().durabilityCost(), player)) {
            deny(player, "lrarmor.scan.durability");
            return;
        }

        int session = nextSession++;
        Job job = new Job(id, session, player.serverLevel().dimension(), player.blockPosition(),
                selection.source(), player.serverLevel().dimension().location(), costStack,
                BuiltInRegistries.ITEM.getKey(costStack.getItem()),
                Math.round(selection.scan().radius()), selection.scan().durationTicks(),
                selection.scan().cooldownTicks(), selection.scan().durabilityCost(), serverTick);
        JOBS.put(id, job);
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
        Iterator<Job> iterator = snapshot.iterator();
        while (iterator.hasNext() && budget > 0) {
            Job job = iterator.next();
            int use = Math.min(share, budget);
            budget -= use;
            process(server, job, use);
            if (job.done) {
                JOBS.remove(job.playerId);
            }
        }
    }

    public static void cancel(UUID playerId) {
        JOBS.remove(playerId);
        LAST_REQUEST.remove(playerId);
    }

    public static void cancelAll() {
        JOBS.clear();
        LAST_REQUEST.clear();
    }

    private static void process(MinecraftServer server, Job job, int budget) {
        ServerPlayer player = server.getPlayerList().getPlayer(job.playerId);
        if (player == null || !player.isAlive() || player.isSpectator()
                || !player.serverLevel().dimension().equals(job.dimension)
                || player.blockPosition().distSqr(job.center) > 4.0D
                || serverTick - job.startedTick > JOB_TIMEOUT_TICKS) {
            job.done = true;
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
        ScanSelection current = select(player);
        if (current == null || !current.source().equals(job.source)
                || !sameScan(current.scan(), job)
                || EffectStateService.isOnCooldown(player, job.source)) {
            deny(player, "lrarmor.scan.invalidated");
            return;
        }
        ItemStack costStack = player.getItemBySlot(job.source.armorSlot().getSlot());
        if (costStack != job.sourceStack
                || !job.sourceItemId.equals(BuiltInRegistries.ITEM.getKey(costStack.getItem()))) {
            deny(player, "lrarmor.scan.invalidated");
            return;
        }
        if (!hasDurability(costStack, job.durabilityCost, player)) {
            deny(player, "lrarmor.scan.durability");
            return;
        }
        if (!player.getAbilities().instabuild && !costStack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)) {
            int before = costStack.getDamageValue();
            costStack.setDamageValue(before + job.durabilityCost);
            if (!EffectStateService.setCooldown(player, job.source, job.cooldownTicks)) {
                costStack.setDamageValue(before);
                return;
            }
        } else if (!EffectStateService.setCooldown(player, job.source, job.cooldownTicks)) {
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
        if (selected.isEmpty()) {
            player.displayClientMessage(Component.translatable("lrarmor.scan.empty")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static boolean sameScan(ResolvedEffect.Scan scan, Job job) {
        return scan.radius() == job.radius
                && scan.durationTicks() == job.durationTicks
                && scan.cooldownTicks() == job.cooldownTicks
                && scan.durabilityCost() == job.durabilityCost;
    }

    private static ScanSelection select(ServerPlayer player) {
        for (EffectContribution contribution : EquipmentService.resolve(player).contributions()) {
            if (contribution.effect() instanceof ResolvedEffect.Scan scan) {
                return new ScanSelection(contribution.source(), scan);
            }
        }
        return null;
    }

    private static boolean hasDurability(ItemStack stack, int cost, ServerPlayer player) {
        if (stack.isEmpty() || cost < 0) {
            return false;
        }
        if (player.getAbilities().instabuild || stack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)) {
            return true;
        }
        int max = stack.getMaxDamage();
        return max > 0 && max - stack.getDamageValue() > cost;
    }

    private static void deny(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), true);
    }

    private record ScanSelection(me.xjqsh.lesraisinsarmor.effect.EffectSource source, ResolvedEffect.Scan scan) {
    }

    private static final class Job {
        private final UUID playerId;
        private final int session;
        private final ResourceKey<Level> dimension;
        private final BlockPos center;
        private final me.xjqsh.lesraisinsarmor.effect.EffectSource source;
        private final ResourceLocation dimensionId;
        private final ItemStack sourceStack;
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
                me.xjqsh.lesraisinsarmor.effect.EffectSource source, ResourceLocation dimensionId,
                ItemStack sourceStack, ResourceLocation sourceItemId, int radius, int durationTicks,
                int cooldownTicks, int durabilityCost, long startedTick) {
            this.playerId = playerId;
            this.session = session;
            this.dimension = dimension;
            this.center = center;
            this.source = source;
            this.dimensionId = dimensionId;
            this.sourceStack = sourceStack;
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
