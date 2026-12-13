package me.xjqsh.lesraisinsarmor.init;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.VisibilityTracker;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.AttributeDiff;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Non-persistent runtime attachments. They are keyed by the entity instance itself, so the
 * integrated server and the client cannot share entries even when their entity IDs collide.
 * Nothing here is serialized; a relog or respawn rebuilds the values from live equipment.
 */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LesRaisinsArmor.MOD_ID);

    public static final Supplier<AttachmentType<AbilityCache.Entry>> ABILITY_CACHE =
            REGISTER.register("ability_cache",
                    () -> AttachmentType.builder(() -> AbilityCache.Entry.EMPTY).build());

    public static final Supplier<AttachmentType<Map<ResourceLocation, AttributeDiff.AttributeDesired>>>
            ATTRIBUTE_STATE = REGISTER.register("attribute_state",
                    () -> AttachmentType.builder(
                            () -> Map.<ResourceLocation, AttributeDiff.AttributeDesired>of()).build());

    public static final Supplier<AttachmentType<VisibilityTracker.Stillness>> VISIBILITY_STATE =
            REGISTER.register("visibility_state",
                    () -> AttachmentType.builder(() -> VisibilityTracker.Stillness.NONE).build());

    private ModAttachments() {
    }
}
