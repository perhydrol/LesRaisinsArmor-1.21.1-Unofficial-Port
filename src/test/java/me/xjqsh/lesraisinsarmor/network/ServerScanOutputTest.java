package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.scan.ScanFailure;
import me.xjqsh.lesraisinsarmor.scan.ScanResult;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ServerScanOutputTest {
    @Test
    void everyDomainFailureMapsToAProtocolReasonByMeaning() {
        for (ScanFailure failure : ScanFailure.values()) {
            ScanFeedbackPayload.Reason reason = ServerScanOutput.toProtocol(failure);
            assertNotEquals(ScanFeedbackPayload.Reason.NONE, reason, failure.name());
        }
        assertEquals(ScanFeedbackPayload.Reason.NO_ABILITY,
                ServerScanOutput.toProtocol(ScanFailure.NO_ABILITY));
        assertEquals(ScanFeedbackPayload.Reason.EQUIPMENT_CHANGED,
                ServerScanOutput.toProtocol(ScanFailure.EQUIPMENT_CHANGED));
        assertEquals(ScanFeedbackPayload.Reason.INCOMPATIBLE,
                ServerScanOutput.toProtocol(ScanFailure.RESULT_UNAVAILABLE));
    }

    @Test
    void legacyActionBarKeysKeepTheOriginalDistinctions() {
        assertEquals("lrarmor.scan.no_helmet", ServerScanOutput.oldClientKey(ScanFailure.NO_ABILITY));
        for (ScanFailure failure : new ScanFailure[] {ScanFailure.STATE_FAILED, ScanFailure.TIMEOUT,
                ScanFailure.CANCELLED, ScanFailure.DIMENSION, ScanFailure.DEATH,
                ScanFailure.EQUIPMENT_CHANGED}) {
            assertEquals("lrarmor.scan.invalidated", ServerScanOutput.oldClientKey(failure),
                    failure.name());
        }
        assertEquals(ScanFeedbackPayload.Reason.DISABLED.translationKey(),
                ServerScanOutput.oldClientKey(ScanFailure.DISABLED));
        assertEquals(ScanFeedbackPayload.Reason.INCOMPATIBLE.translationKey(),
                ServerScanOutput.oldClientKey(ScanFailure.RESULT_UNAVAILABLE));
    }

    @Test
    void prepareRejectsUnencodableOffsetsWithoutTouchingState() {
        ResourceLocation overworld = ResourceLocation.withDefaultNamespace("overworld");
        ScanResult valid = new ScanResult(1, overworld, BlockPos.ZERO, 100,
                List.of(new BlockPos(1, 0, 0)));
        ScanResult tooFar = new ScanResult(1, overworld, BlockPos.ZERO, 100,
                List.of(new BlockPos(20, 0, 0)));

        assertNotNull(ServerScanOutput.preparePayload(valid));
        assertNull(ServerScanOutput.preparePayload(tooFar));
    }
}
