package me.xjqsh.lesraisinsarmor.test;

import io.netty.buffer.Unpooled;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScanFeedbackPayloadTest {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");

    @Test
    void startedDeniedAndCancelledRoundTrip() {
        assertRoundTrip(ScanFeedbackPayload.started(7, OVERWORLD, 600));
        assertRoundTrip(ScanFeedbackPayload.denied(ScanFeedbackPayload.Reason.NO_ABILITY));
        assertRoundTrip(ScanFeedbackPayload.cancelled(7,
                ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED));
    }

    @Test
    void malformedFeedbackIsRejectedAtTheBoundary() {
        assertThrows(IllegalArgumentException.class, () -> new ScanFeedbackPayload(
                ScanFeedbackPayload.Kind.STARTED, 0, ScanFeedbackPayload.Reason.NONE,
                Optional.of(OVERWORLD), 600));
        assertThrows(IllegalArgumentException.class, () -> new ScanFeedbackPayload(
                ScanFeedbackPayload.Kind.DENIED, 0, ScanFeedbackPayload.Reason.NONE,
                Optional.empty(), 0));
        assertThrows(IllegalArgumentException.class, () -> new ScanFeedbackPayload(
                ScanFeedbackPayload.Kind.CANCELLED, 1, ScanFeedbackPayload.Reason.NONE,
                Optional.empty(), 0));
        assertThrows(IllegalArgumentException.class, () -> new ScanFeedbackPayload(
                ScanFeedbackPayload.Kind.STARTED, 1, ScanFeedbackPayload.Reason.NONE,
                Optional.of(OVERWORLD), 601));
    }

    private static void assertRoundTrip(ScanFeedbackPayload payload) {
        RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                .decorator(RegistryAccess.EMPTY, ConnectionType.OTHER).apply(Unpooled.buffer());
        try {
            ScanFeedbackPayload.STREAM_CODEC.encode(buffer, payload);
            assertEquals(payload, ScanFeedbackPayload.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
