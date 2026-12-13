package me.xjqsh.lesraisinsarmor.data;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

/**
 * Tag identities owned by this mod. Entity type tags are reloadable; the equipment entry checks the
 * tag on every refresh so removing an entity type disables effects on the next check without
 * touching vanilla equipment mechanics.
 */
public final class ModTags {
    public static final TagKey<EntityType<?>> EQUIPMENT_WEARERS = TagKey.create(
            Registries.ENTITY_TYPE, id("equipment_wearers"));

    /** Damage types that this mod treats as bullets. TaCZ is nested with required=false. */
    public static final TagKey<DamageType> BULLETS = TagKey.create(Registries.DAMAGE_TYPE, id("bullets"));

    /** Damage types that are contact damage such as cactus and sweet berry bushes. */
    public static final TagKey<DamageType> CONTACT = TagKey.create(Registries.DAMAGE_TYPE, id("contact"));

    /** Damage types treated as magic damage for defensive bonuses. Data packs can extend it. */
    public static final TagKey<DamageType> MAGIC_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, id("magic"));

    /** Extra blocks excluded from active ore scanning. */
    public static final TagKey<Block> ORE_SCAN_BLACKLIST = TagKey.create(Registries.BLOCK, id("ore_scan_blacklist"));

    /** Common ore tag; data packs may extend it. */
    public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("c", "ores"));

    public static final TagKey<Block> ORE_GROUND_STONE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("c", "ore_bearing_ground/stone"));
    public static final TagKey<Block> ORE_GROUND_DEEPSLATE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("c", "ore_bearing_ground/deepslate"));
    public static final TagKey<Block> ORE_GROUND_NETHERRACK = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("c", "ore_bearing_ground/netherrack"));

    private ModTags() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
