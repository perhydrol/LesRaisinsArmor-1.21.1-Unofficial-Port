package me.xjqsh.lesraisinsarmor.item;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.client.ArmorTooltip;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.init.ModArmorMaterials;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

public class LrArmorItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final String defaultSuitIdf;
    private final @Nullable Supplier<MobEffect> suitEffect;

    public LrArmorItem(String suitIdf, ArmorItem.Type slot, Item.Properties properties,
            @Nullable Supplier<MobEffect> suitEffect) {
        super(ModArmorMaterials.DEFAULT, slot, properties);
        this.defaultSuitIdf = suitIdf;
        this.suitEffect = suitEffect;
    }

    /**
     * The suit ID comes from the data map when it is available, otherwise the ID captured at
     * registration. The renderer and tooltip use the same value.
     */
    public String getSuitIdf() {
        ArmorDefinition definition = ArmorDataMaps.armor(this);
        return definition == null ? defaultSuitIdf : definition.suit();
    }

    public String getDefaultSuitIdf() {
        return defaultSuitIdf;
    }

    @Override
    public int getDefense() {
        ArmorDefinition definition = ArmorDataMaps.armor(this);
        return definition == null ? super.getDefense() : definition.defense();
    }

    @Override
    public float getToughness() {
        ArmorDefinition definition = ArmorDataMaps.armor(this);
        return definition == null ? super.getToughness() : definition.toughness();
    }

    public float getKnockbackResistance() {
        ArmorDefinition definition = ArmorDataMaps.armor(this);
        return definition == null ? 0.0F : definition.knockbackResistance();
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        return definition == null ? stack.getOrDefault(DataComponents.MAX_DAMAGE, 0) : definition.maxDurability();
    }

    public int getMaxDurability(ItemStack stack) {
        return getMaxDamage(stack);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        return definition == null ? super.getEnchantmentValue() : definition.enchantmentValue();
    }

    @Override
    public @NotNull Holder<SoundEvent> getEquipSound() {
        ArmorDefinition definition = ArmorDataMaps.armor(this);
        return definition == null ? super.getEquipSound() : definition.equipSound();
    }

    @Override
    public boolean isValidRepairItem(@NotNull ItemStack toRepair, @NotNull ItemStack repair) {
        ArmorDefinition definition = ArmorDataMaps.armor(toRepair);
        if (definition == null) {
            return super.isValidRepairItem(toRepair, repair);
        }
        Ingredient ingredient = definition.repairIngredient();
        return !ingredient.isEmpty() && ingredient.test(repair);
    }

    @Override
    public @NotNull ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        if (!CommonConfig.enableArmorAttribute.get()) {
            return ItemAttributeModifiers.EMPTY;
        }
        ArmorDefinition definition = ArmorDataMaps.armor(stack);
        if (definition == null) {
            return super.getDefaultAttributeModifiers(stack);
        }
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(getType().getSlot());
        builder.add(Attributes.ARMOR, new AttributeModifier(
                ArmorModifierIds.base(this, Attributes.ARMOR),
                definition.defense(),
                AttributeModifier.Operation.ADD_VALUE), group);
        builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(
                ArmorModifierIds.base(this, Attributes.ARMOR_TOUGHNESS),
                definition.toughness(),
                AttributeModifier.Operation.ADD_VALUE), group);
        if (definition.knockbackResistance() > 0.0F) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(
                    ArmorModifierIds.base(this, Attributes.KNOCKBACK_RESISTANCE),
                    definition.knockbackResistance(),
                    AttributeModifier.Operation.ADD_VALUE), group);
        }
        return builder.build();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 20, state -> {
            state.setAnimation(DefaultAnimations.IDLE);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, Item.TooltipContext context,
            @Nonnull List<Component> tooltipComponents, @Nonnull TooltipFlag tooltipFlag) {
        if (FMLEnvironment.dist.isClient()) {
            ArmorTooltip.append(this, stack, tooltipComponents);
        }
    }

    public void applyEffect(Player player) {
        if (suitEffect == null) {
            return;
        }
        MobEffect effect = suitEffect.get();
        if (effect != null) {
            player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 250));
        }
    }

    public boolean isPartEquipped(Player player, ArmorItem.Type slot) {
        ItemStack equipItem = player.getItemBySlot(slot.getSlot());
        if (equipItem.getItem() instanceof LrArmorItem item) {
            return item.getSuitIdf().equals(this.getSuitIdf());
        }
        return false;
    }

    public int getSuitCount(Player player, @Nonnull ItemStack stack) {
        if (!(stack.getItem() instanceof LrArmorItem item)) {
            return 0;
        }
        ItemStack equipItem = player.getItemBySlot(item.getEquipmentSlot());
        if (!stack.equals(equipItem)) {
            return 0;
        }
        return getSuitCount(player);
    }

    public int getSuitCount(Player player) {
        return getSuitCount(player, this.getSuitIdf());
    }

    public static int getSuitCount(Player player, String suitIdf) {
        int count = 0;
        for (EquipmentSlot slot : ArmorSlots.EQUIPMENT) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof LrArmorItem item && item.getSuitIdf().equals(suitIdf)) {
                count++;
            }
        }
        return count;
    }
}
