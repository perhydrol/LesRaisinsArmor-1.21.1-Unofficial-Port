package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.ModTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Entity-type tag gate for equipment-derived gameplay. Vanilla armor attributes still follow the
 * normal equipment path for every entity; only this mod's passive effects require the tag.
 */
public final class WearerTags {
    private WearerTags() {
    }

    public static boolean isWearer(Entity entity) {
        return entity instanceof LivingEntity && isWearerType(entity);
    }

    public static boolean isWearerType(Entity entity) {
        return entity.getType().is(ModTags.EQUIPMENT_WEARERS);
    }
}
