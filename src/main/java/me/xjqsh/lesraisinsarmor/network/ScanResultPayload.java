package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.scan.ScanResult;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Bounded scan result sent only to the requesting player. Positions are relative to the center and
 * packed into 15 bits each; the codec itself rejects oversized lists and invalid ranges.
 */
public record ScanResultPayload(int session, ResourceLocation dimension, BlockPos center,
        int durationTicks, List<Integer> packedOffsets) implements CustomPacketPayload {
    public static final int MAX_RESULTS = ScanResult.MAX_POSITIONS;
    public static final int OFFSET_RANGE = 16;
    public static final int MAX_DURATION_TICKS = ScanResult.MAX_DURATION_TICKS;

    public static final Type<ScanResultPayload> TYPE = new Type<>(id("scan_result"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScanResultPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ScanResultPayload::session,
                    ResourceLocation.STREAM_CODEC, ScanResultPayload::dimension,
                    BlockPos.STREAM_CODEC, ScanResultPayload::center,
                    ByteBufCodecs.VAR_INT, ScanResultPayload::durationTicks,
                    ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MAX_RESULTS)), ScanResultPayload::packedOffsets,
                    ScanResultPayload::new);

    public ScanResultPayload {
        if (session < 0) {
            throw new IllegalArgumentException("Negative scan session");
        }
        if (dimension == null || center == null) {
            throw new IllegalArgumentException("Scan result dimension and center are required");
        }
        if (durationTicks < 1 || durationTicks > MAX_DURATION_TICKS) {
            throw new IllegalArgumentException("Invalid scan duration");
        }
        if (packedOffsets == null || packedOffsets.size() > MAX_RESULTS) {
            throw new IllegalArgumentException("Scan result count exceeds " + MAX_RESULTS);
        }
        for (Integer packed : packedOffsets) {
            if (packed == null || packed < 0 || packed > 0x3FFFF) {
                throw new IllegalArgumentException("Invalid packed scan offset");
            }
            int x = (packed >> 12) & 0x3F;
            int y = (packed >> 6) & 0x3F;
            int z = packed & 0x3F;
            if (x > OFFSET_RANGE * 2 || y > OFFSET_RANGE * 2 || z > OFFSET_RANGE * 2) {
                throw new IllegalArgumentException("Packed scan offset exceeds the supported range");
            }
        }
        packedOffsets = List.copyOf(packedOffsets);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static int pack(BlockPos center, BlockPos pos) {
        int dx = pos.getX() - center.getX();
        int dy = pos.getY() - center.getY();
        int dz = pos.getZ() - center.getZ();
        if (Math.abs(dx) > OFFSET_RANGE || Math.abs(dy) > OFFSET_RANGE || Math.abs(dz) > OFFSET_RANGE) {
            throw new IllegalArgumentException("Scan offset outside supported range");
        }
        int x = dx + OFFSET_RANGE;
        int y = dy + OFFSET_RANGE;
        int z = dz + OFFSET_RANGE;
        return (x << 12) | (y << 6) | z;
    }

    public static BlockPos unpack(BlockPos center, int packed) {
        int x = (packed >> 12) & 0x3F;
        int y = (packed >> 6) & 0x3F;
        int z = packed & 0x3F;
        return center.offset(x - OFFSET_RANGE, y - OFFSET_RANGE, z - OFFSET_RANGE);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
