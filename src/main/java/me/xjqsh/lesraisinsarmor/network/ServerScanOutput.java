package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.scan.ScanFailure;
import me.xjqsh.lesraisinsarmor.scan.ScanOutput;
import me.xjqsh.lesraisinsarmor.scan.ScanResult;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Network adapter for one scan request/player call. It owns channel checks, payload construction
 * and the legacy action-bar messages. The adapter wraps the player for the duration of a call; the
 * scan job never stores it. Domain failures map by meaning in {@link #toProtocol(ScanFailure)}.
 */
public final class ServerScanOutput implements ScanOutput {
    private final ServerPlayer player;

    public ServerScanOutput(ServerPlayer player) {
        this.player = player;
    }

    @Override
    public boolean canReceiveResult() {
        return player.connection.hasChannel(ScanResultPayload.TYPE);
    }

    @Override
    public boolean canReceiveFeedback() {
        return player.connection.hasChannel(ScanFeedbackPayload.TYPE);
    }

    @Override
    public void accepted(int session, ResourceLocation dimension, int waitTicks) {
        if (canReceiveFeedback()) {
            send(ScanFeedbackPayload.started(session, dimension, waitTicks));
        }
    }

    @Override
    public void rejected(ScanFailure reason) {
        if (canReceiveFeedback()) {
            send(ScanFeedbackPayload.denied(toProtocol(reason)));
        } else {
            legacyMessage(reason);
        }
    }

    @Override
    public void cancelled(int session, ScanFailure reason, boolean notifyLegacyClients) {
        if (canReceiveFeedback()) {
            send(ScanFeedbackPayload.cancelled(session, toProtocol(reason)));
        } else if (notifyLegacyClients) {
            legacyMessage(reason);
        }
    }

    @Override
    public Prepared prepare(ScanResult result) {
        return preparePayload(result);
    }

    static Prepared preparePayload(ScanResult result) {
        List<Integer> packed = new ArrayList<>(result.positions().size());
        try {
            for (BlockPos position : result.positions()) {
                packed.add(ScanResultPayload.pack(result.center(), position));
            }
            return new PreparedResult(new ScanResultPayload(result.session(), result.dimension(),
                    result.center(), result.durationTicks(), packed), result.positions().isEmpty());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    @Override
    public void succeeded(Prepared prepared, boolean empty) {
        PreparedResult result = (PreparedResult) prepared;
        PacketDistributor.sendToPlayer(player, result.payload());
        if (empty && !canReceiveFeedback()) {
            player.displayClientMessage(Component.translatable("lrarmor.scan.empty")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private void legacyMessage(ScanFailure reason) {
        player.displayClientMessage(Component.translatable(oldClientKey(reason))
                .withStyle(ChatFormatting.GRAY), true);
    }

    private void send(ScanFeedbackPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Explicit meaning-based mapping; domain enum ordinals are never put on the wire. */
    public static ScanFeedbackPayload.Reason toProtocol(ScanFailure failure) {
        if (failure == null) {
            return ScanFeedbackPayload.Reason.INCOMPATIBLE;
        }
        return switch (failure) {
            case DISABLED -> ScanFeedbackPayload.Reason.DISABLED;
            case BUSY -> ScanFeedbackPayload.Reason.BUSY;
            case NO_ABILITY -> ScanFeedbackPayload.Reason.NO_ABILITY;
            case COOLDOWN -> ScanFeedbackPayload.Reason.COOLDOWN;
            case DURABILITY -> ScanFeedbackPayload.Reason.DURABILITY;
            case INVALIDATED -> ScanFeedbackPayload.Reason.INVALIDATED;
            case TIMEOUT -> ScanFeedbackPayload.Reason.TIMEOUT;
            case CANCELLED -> ScanFeedbackPayload.Reason.CANCELLED;
            case STATE_FAILED -> ScanFeedbackPayload.Reason.STATE_FAILED;
            case DIMENSION -> ScanFeedbackPayload.Reason.DIMENSION;
            case DEATH -> ScanFeedbackPayload.Reason.DEATH;
            case EQUIPMENT_CHANGED -> ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED;
            case INCOMPATIBLE, RESULT_UNAVAILABLE -> ScanFeedbackPayload.Reason.INCOMPATIBLE;
        };
    }

    /** H2a clients only know the original action-bar keys. */
    public static String oldClientKey(ScanFailure failure) {
        if (failure == null) {
            return ScanFeedbackPayload.Reason.INCOMPATIBLE.translationKey();
        }
        return switch (failure) {
            case NO_ABILITY -> "lrarmor.scan.no_helmet";
            case STATE_FAILED, TIMEOUT, CANCELLED, DIMENSION, DEATH, EQUIPMENT_CHANGED ->
                    "lrarmor.scan.invalidated";
            default -> toProtocol(failure).translationKey();
        };
    }

    private record PreparedResult(ScanResultPayload payload, boolean empty) implements Prepared {
    }
}
