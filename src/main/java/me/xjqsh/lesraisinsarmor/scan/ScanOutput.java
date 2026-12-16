package me.xjqsh.lesraisinsarmor.scan;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Small output boundary for one scan. Domain logic asks whether the peer can receive results or
 * feedback, reports accepted/rejected/cancelled outcomes and prepares a result before charging.
 * Preparing must not send anything or mutate player state; only {@link #succeeded} sends the
 * already prepared result after the durability and cooldown commit.
 */
public interface ScanOutput {
    boolean canReceiveResult();

    boolean canReceiveFeedback();

    void accepted(int session, ResourceLocation dimension, int waitTicks);

    void rejected(ScanFailure reason);

    void cancelled(int session, ScanFailure reason, boolean notifyLegacyClients);

    /** Returns null when the result cannot be encoded; no state is touched in that case. */
    @Nullable
    Prepared prepare(ScanResult result);

    void succeeded(Prepared prepared, boolean empty);

    /** Opaque already-prepared packet owned by the adapter implementation. */
    interface Prepared {
    }
}
