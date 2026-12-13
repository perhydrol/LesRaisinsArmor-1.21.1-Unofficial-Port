package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Empty scan intent. The client never supplies a radius, center, reward, ore list or cooldown; all
 * of those are validated or derived on the server.
 */
public record ScanRequestPayload() implements CustomPacketPayload {
    public static final ScanRequestPayload INSTANCE = new ScanRequestPayload();
    public static final Type<ScanRequestPayload> TYPE = new Type<>(id("scan_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScanRequestPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
