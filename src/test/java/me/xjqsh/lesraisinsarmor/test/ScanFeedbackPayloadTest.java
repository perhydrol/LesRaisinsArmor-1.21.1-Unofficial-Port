package me.xjqsh.lesraisinsarmor.test;

import io.netty.buffer.Unpooled;
import io.netty.buffer.ByteBufUtil;
import me.xjqsh.lesraisinsarmor.network.ScanFeedbackPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Arrays;
import java.util.List;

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

    @Test
    void enumOrderAndWireBytesStayFrozen() {
        assertEquals(List.of("STARTED", "DENIED", "CANCELLED"), Arrays.stream(
                ScanFeedbackPayload.Kind.values()).map(Enum::name).toList());
        assertEquals(List.of("NONE", "DISABLED", "BUSY", "NO_ABILITY", "COOLDOWN", "DURABILITY",
                        "INVALIDATED", "TIMEOUT", "CANCELLED", "STATE_FAILED", "DIMENSION", "DEATH",
                        "EQUIPMENT_CHANGED", "INCOMPATIBLE"), Arrays.stream(
                        ScanFeedbackPayload.Reason.values()).map(Enum::name).toList());

        ScanFeedbackPayload started = ScanFeedbackPayload.started(7, OVERWORLD, 600);
        ScanFeedbackPayload denied = ScanFeedbackPayload.denied(
                ScanFeedbackPayload.Reason.NO_ABILITY);
        ScanFeedbackPayload cancelled = ScanFeedbackPayload.cancelled(7,
                ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED);
        assertEquals("00070001136d696e6563726166743a6f766572776f726c64d804", encodeHex(started));
        assertEquals("0100030000", encodeHex(denied));
        assertEquals("02070c0000", encodeHex(cancelled));
        assertEquals(started, decodeHex("00070001136d696e6563726166743a6f766572776f726c64d804"));
        assertEquals(denied, decodeHex("0100030000"));
        assertEquals(cancelled, decodeHex("02070c0000"));
    }

    private static String encodeHex(ScanFeedbackPayload payload) {
        RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                .decorator(RegistryAccess.EMPTY, ConnectionType.OTHER).apply(Unpooled.buffer());
        try {
            ScanFeedbackPayload.STREAM_CODEC.encode(buffer, payload);
            return ByteBufUtil.hexDump(buffer);
        } finally {
            buffer.release();
        }
    }

    private static ScanFeedbackPayload decodeHex(String hex) {
        RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                .decorator(RegistryAccess.EMPTY, ConnectionType.OTHER)
                .apply(Unpooled.wrappedBuffer(ByteBufUtil.decodeHexDump(hex)));
        try {
            return ScanFeedbackPayload.STREAM_CODEC.decode(buffer);
        } finally {
            buffer.release();
        }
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
