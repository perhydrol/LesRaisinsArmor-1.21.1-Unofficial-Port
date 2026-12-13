package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.client.scan.OreColorEntry;
import me.xjqsh.lesraisinsarmor.network.ScanResultPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScanResultPayloadTest {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");

    @Test
    void packedOffsetsRoundTripWithinTheSupportedSphere() {
        BlockPos center = new BlockPos(100, 64, -20);
        for (int x = -16; x <= 16; x += 4) {
            for (int y = -16; y <= 16; y += 4) {
                for (int z = -16; z <= 16; z += 4) {
                    BlockPos pos = center.offset(x, y, z);
                    assertEquals(pos, ScanResultPayload.unpack(center,
                            ScanResultPayload.pack(center, pos)));
                }
            }
        }
    }

    @Test
    void offsetsOutsideTheBoundedRangeAreRejected() {
        BlockPos center = BlockPos.ZERO;
        assertThrows(IllegalArgumentException.class,
                () -> ScanResultPayload.pack(center, center.offset(17, 0, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> ScanResultPayload.pack(center, center.offset(0, -17, 0)));
    }

    @Test
    void payloadValidatesDurationAndCount() {
        assertThrows(IllegalArgumentException.class, () -> new ScanResultPayload(1, OVERWORLD,
                BlockPos.ZERO, 0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ScanResultPayload(1, OVERWORLD,
                BlockPos.ZERO, 201, List.of()));
        List<Integer> tooMany = new ArrayList<>();
        for (int i = 0; i <= ScanResultPayload.MAX_RESULTS; i++) {
            tooMany.add(0);
        }
        assertThrows(IllegalArgumentException.class, () -> new ScanResultPayload(1, OVERWORLD,
                BlockPos.ZERO, 100, tooMany));
        assertThrows(IllegalArgumentException.class, () -> new ScanResultPayload(-1, OVERWORLD,
                BlockPos.ZERO, 100, List.of()));
    }

    @Test
    void cacheEntryRejectsInvalidInputsAndKeepsImmutableSprites() {
        OreColorEntry.SpriteDigest digest = new OreColorEntry.SpriteDigest("minecraft:block/stone",
                16, 16, 1, "abc");
        OreColorEntry entry = new OreColorEntry("minecraft:coal_ore", 1, "model",
                List.of(digest), "minecraft:stone", "bg", 0xFF4A4A4A, 0.5F, "CLUSTERED");
        assertEquals(1, entry.sprites().size());
        assertThrows(IllegalArgumentException.class, () -> new OreColorEntry("", 1, "model",
                List.of(digest), "minecraft:stone", "bg", 0xFF4A4A4A, 0.5F, "CLUSTERED"));
        assertThrows(IllegalArgumentException.class, () -> new OreColorEntry("minecraft:coal_ore", 1,
                "model", List.of(new OreColorEntry.SpriteDigest("bad", 0, 16, 1, "x")),
                "minecraft:stone", "bg", 0xFF4A4A4A, 0.5F, "CLUSTERED"));
    }
}
