package me.xjqsh.lesraisinsarmor.client.scan;

import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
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
 * the scan-granting equipment.
 */
public final class ScanClientState {
    private static final int MAX_CENTER_DISTANCE = 64;
    private static final int EQUIPMENT_CHECK_INTERVAL = 10;

    private static Result current;
    private static int newestSession;
    private static long lastEquipmentCheck;

    private ScanClientState() {
    }

    public static void accept(ScanResultPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        if (!level.dimension().location().equals(payload.dimension())) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(payload.center());
        if (player.position().distanceToSqr(center) > (double) MAX_CENTER_DISTANCE * MAX_CENTER_DISTANCE) {
            return;
        }
        if (payload.session() < newestSession) {
            return;
        }
        List<BlockPos> positions = new ArrayList<>(payload.packedOffsets().size());
        int maxDistance = 0;
        for (int packed : payload.packedOffsets()) {
            BlockPos pos;
            try {
                pos = ScanResultPayload.unpack(payload.center(), packed);
            } catch (RuntimeException exception) {
                return;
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
                now + payload.durationTicks(), List.copyOf(positions));
        lastEquipmentCheck = now;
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
            boolean hasScan = EquipmentService.resolve(player).contributions().stream()
                    .anyMatch(contribution -> contribution.effect() instanceof ResolvedEffect.Scan);
            if (!hasScan) {
                clear();
            }
        }
    }

    public static Result current() {
        return current;
    }

    public static void clear() {
        current = null;
        newestSession = 0;
    }

    public static void reload() {
        clear();
    }

    /**
     * Immutable snapshot consumed by the renderer. revealRadius grows during the first 8 ticks and
     * fade starts in the final 12 ticks.
     */
    public record Result(int session, ResourceLocation dimension, BlockPos center, int radius,
            int durationTicks, long startTick, long endTick, List<BlockPos> positions) {
        public double revealRadius(long now) {
            double elapsed = Math.max(0L, now - startTick);
            return radius * Math.min(1.0D, elapsed / 8.0D);
        }

        public float fadeAlpha(long now) {
            long remaining = endTick - (now - startTick);
            if (remaining >= 12L) {
                return 1.0F;
            }
            return Math.max(0.0F, remaining / 12.0F);
        }

        public boolean expired(long now) {
            return now - startTick > durationTicks;
        }
    }
}
