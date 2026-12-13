package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView;
import me.xjqsh.lesraisinsarmor.client.hud.AbilityHud;
import me.xjqsh.lesraisinsarmor.network.ScanResultPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-only immutable scan result cache. The server remains authoritative; this cache validates
 * bounds again, rejects stale sessions and clears on dimension, expiry, logout, reload, or losing
 * the scan-granting equipment. The session watermark is only reset by a new connection, not by
 * clearing the visible result, so a duplicate or replayed packet cannot revive old geometry.
 */
public final class ScanClientState {
    private static final int MAX_CENTER_DISTANCE = 64;
    private static final int EQUIPMENT_CHECK_INTERVAL = 10;

    private static Result current;
    private static int newestSession;
    private static long lastEquipmentCheck;

    private ScanClientState() {
    }

    public static boolean accept(ScanResultPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return false;
        }
        if (!level.dimension().location().equals(payload.dimension())) {
            return false;
        }
        Vec3 center = Vec3.atCenterOf(payload.center());
        if (player.position().distanceToSqr(center) > (double) MAX_CENTER_DISTANCE * MAX_CENTER_DISTANCE) {
            return false;
        }
        if (payload.session() <= newestSession) {
            return false;
        }
        if (!ScanRequestTracker.acceptsResult(payload.session())) {
            return false;
        }
        List<BlockPos> positions = new ArrayList<>(payload.packedOffsets().size());
        int maxDistance = 0;
        for (int packed : payload.packedOffsets()) {
            BlockPos pos;
            try {
                pos = ScanResultPayload.unpack(payload.center(), packed);
            } catch (RuntimeException exception) {
                ScanRequestTracker.finishResult(payload.session(), level.getGameTime());
                return false;
            }
            if (level.isLoaded(pos)) {
                positions.add(pos);
                maxDistance = Math.max(maxDistance, (int) Math.ceil(Math.sqrt(pos.distSqr(payload.center()))));
            }
        }
        newestSession = payload.session();
        long now = level.getGameTime();
        current = new Result(payload.session(), payload.dimension(), payload.center(),
                Math.max(1, maxDistance), payload.durationTicks(), now,
                now + payload.durationTicks(), List.copyOf(positions), payload.packedOffsets().size());
        lastEquipmentCheck = now;
        ScanRequestTracker.finishResult(payload.session(), now);
        boolean serverSuppressedActionBar = minecraft.getConnection() != null
                && minecraft.getConnection().hasChannel(
                        me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload.TYPE);
        // Empty means the server found nothing, not that every found position was outside loaded
        // chunks. Preserve the distinction in the action-bar fallback as well.
        if (serverSuppressedActionBar && !AbilityHud.canShowFeedback()) {
            String key = payload.packedOffsets().isEmpty()
                    ? "lrarmor.scan.empty"
                    : positions.isEmpty() ? "hud.lrarmor.not_loaded" : null;
            if (key != null) {
                player.displayClientMessage(net.minecraft.network.chat.Component
                        .translatable(key)
                        .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            }
        }
        return true;
    }

    public static void tick() {
        if (current == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || !level.dimension().location().equals(current.dimension)) {
            clear();
            return;
        }
        long now = level.getGameTime();
        if (now - current.startTick > current.durationTicks + 20L) {
            clear();
            return;
        }
        if (now - lastEquipmentCheck >= EQUIPMENT_CHECK_INTERVAL) {
            lastEquipmentCheck = now;
            if (!ClientEquipmentView.hasScanAbility()) {
                clear();
            }
        }
    }

    public static Result current() {
        return current;
    }

    /** Clears visible geometry while keeping the session watermark. */
    public static void clear() {
        current = null;
    }

    /** New connection: discard both geometry and the replay watermark. */
    public static void reset() {
        current = null;
        newestSession = 0;
        lastEquipmentCheck = 0L;
    }

    public static void reload() {
        clear();
    }

    /**
     * Immutable snapshot consumed by the renderer and HUD. {@code serverCount} preserves the fact
     * that the server returned ores even when none of them are loaded on this client.
     */
    public record Result(int session, ResourceLocation dimension, BlockPos center, int radius,
            int durationTicks, long startTick, long endTick, List<BlockPos> positions, int serverCount) {
        public Result(int session, ResourceLocation dimension, BlockPos center, int radius,
                int durationTicks, long startTick, long endTick, List<BlockPos> positions) {
            this(session, dimension, center, radius, durationTicks, startTick, endTick, positions,
                    positions.size());
        }

        public double revealRadius(long now) {
            double elapsed = Math.max(0L, now - startTick);
            return radius * Math.min(1.0D, elapsed / 8.0D);
        }

        public float fadeAlpha(long now) {
            long remaining = endTick - now;
            if (remaining >= 12L) {
                return 1.0F;
            }
            return Math.max(0.0F, remaining / 12.0F);
        }

        public boolean expired(long now) {
            return now - startTick > durationTicks;
        }

        public long remainingTicks(long now) {
            return Math.max(0L, endTick - now);
        }

        public int remainingSeconds(long now) {
            return (int) Math.ceil(remainingTicks(now) / 20.0D);
        }

        public boolean serverEmpty() {
            return serverCount == 0;
        }

        public boolean visibleAt(long now) {
            return remainingTicks(now) > 0L;
        }
    }
}
