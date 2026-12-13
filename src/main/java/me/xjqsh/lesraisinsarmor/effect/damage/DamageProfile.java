package me.xjqsh.lesraisinsarmor.effect.damage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Immutable damage-source facts extracted by the event adapter. Pure damage math never receives a
 * DamageSource, DamageContainer or a mutable event.
 */
public record DamageProfile(@Nullable ResourceLocation type, Set<TagKey<DamageType>> tags) {
    public DamageProfile {
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }
}
