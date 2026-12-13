package me.xjqsh.lesraisinsarmor.effect.damage;

import me.xjqsh.lesraisinsarmor.data.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Immutable damage-source facts extracted by the event adapter. Pure damage math never receives a
 * DamageSource, DamageContainer or a mutable event.
 *
 * <p>Bullet classification is explicit: a damage type in {@code #lrarmor:bullets} is a bullet even
 * when another data pack also adds it to {@code #minecraft:is_projectile}. The non-bullet projectile
 * category therefore excludes bullets, so one hit can never receive both specializations.</p>
 */
public record DamageProfile(@Nullable ResourceLocation type, Set<TagKey<DamageType>> tags) {
    public DamageProfile {
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }

    public boolean isBullet() {
        return tags.contains(ModTags.BULLETS);
    }

    public boolean isProjectile() {
        return tags.contains(DamageTypeTags.IS_PROJECTILE);
    }

    public boolean isArmorBypassing() {
        return tags.contains(DamageTypeTags.BYPASSES_ARMOR);
    }

    public boolean isFire() {
        return tags.contains(DamageTypeTags.IS_FIRE);
    }

    public boolean isExplosion() {
        return tags.contains(DamageTypeTags.IS_EXPLOSION);
    }

    public boolean isFall() {
        return tags.contains(DamageTypeTags.IS_FALL);
    }

    public boolean isContact() {
        return tags.contains(ModTags.CONTACT);
    }

    public boolean isMagic() {
        return tags.contains(ModTags.MAGIC_DAMAGE);
    }
}
