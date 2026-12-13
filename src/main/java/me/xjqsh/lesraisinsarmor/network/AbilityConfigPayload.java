package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server-effective ability switches. Common config is not guaranteed to match on both sides, so
 * the server sends the values it actually uses for resolution. Clients without this optional
 * channel fall back to their local common config for display only; the server still revalidates
 * every request.
 */
public record AbilityConfigPayload(boolean attributeEffects, boolean suitEffects, boolean activeScan)
        implements CustomPacketPayload {
    public static final Type<AbilityConfigPayload> TYPE = new Type<>(id("ability_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityConfigPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, AbilityConfigPayload::attributeEffects,
                    ByteBufCodecs.BOOL, AbilityConfigPayload::suitEffects,
                    ByteBufCodecs.BOOL, AbilityConfigPayload::activeScan,
                    AbilityConfigPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
