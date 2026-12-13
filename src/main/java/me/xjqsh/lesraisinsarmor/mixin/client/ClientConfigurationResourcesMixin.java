package me.xjqsh.lesraisinsarmor.mixin.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Optional;

/**
 * Defensive fallback for the configuration-stage registry resource provider. NeoForge can ask the
 * client to read synced datapack-registry entries from a "known pack" instead of sending their NBT.
 * If that local pack view is stale or missing a generated file, vanilla throws
 * {@code Failed to parse local data} and the client cannot finish configuration.
 *
 * <p>The client's normal resource manager is already loaded and contains the same mod data. Use it
 * only when the known-pack provider has no entry for the requested path. Server-provided data still
 * wins, and known-pack compression remains enabled.</p>
 */
@Mixin(ClientConfigurationPacketListenerImpl.class)
public abstract class ClientConfigurationResourcesMixin {
    @ModifyArg(
            method = "runWithResources",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;",
                    ordinal = 1),
            index = 0)
    private static Object lrarmor$fallbackToClientResources(Object provider) {
        if (!(provider instanceof ResourceProvider primary)) {
            return provider;
        }
        ResourceProvider fallback = Minecraft.getInstance().getResourceManager();
        if (fallback == null || fallback == primary || primary == ResourceProvider.EMPTY) {
            return provider;
        }
        return (ResourceProvider) location -> lrarmor$getResource(primary, fallback, location);
    }

    private static Optional<Resource> lrarmor$getResource(ResourceProvider primary,
            ResourceProvider fallback, ResourceLocation location) {
        Optional<Resource> resource = primary.getResource(location);
        if (resource.isPresent()) {
            return resource;
        }
        Optional<Resource> local = fallback.getResource(location);
        if (local.isPresent()) {
            LesRaisinsArmor.LOGGER.warn(
                    "Known-pack provider was missing {}; using the loaded client resource pack",
                    location);
        }
        return local;
    }
}
